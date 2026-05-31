package com.zapret.android.vpn

import java.net.InetAddress
import java.nio.ByteBuffer

object PacketUtil {

    fun readUShort(buf: ByteArray, offset: Int): Int =
        ((buf[offset].toInt() and 0xFF) shl 8) or (buf[offset + 1].toInt() and 0xFF)

    fun writeUShort(buf: ByteArray, offset: Int, value: Int) {
        buf[offset] = ((value shr 8) and 0xFF).toByte()
        buf[offset + 1] = (value and 0xFF).toByte()
    }

    fun readUInt(buf: ByteArray, offset: Int): Long {
        return ((buf[offset].toLong() and 0xFF) shl 24) or
                ((buf[offset + 1].toLong() and 0xFF) shl 16) or
                ((buf[offset + 2].toLong() and 0xFF) shl 8) or
                (buf[offset + 3].toLong() and 0xFF)
    }

    fun writeUInt(buf: ByteArray, offset: Int, value: Long) {
        buf[offset] = ((value shr 24) and 0xFF).toByte()
        buf[offset + 1] = ((value shr 16) and 0xFF).toByte()
        buf[offset + 2] = ((value shr 8) and 0xFF).toByte()
        buf[offset + 3] = (value and 0xFF).toByte()
    }

    fun ipChecksum(buf: ByteArray, offset: Int, length: Int): Int {
        var sum = 0L
        var i = offset
        while (i < offset + length - 1) {
            sum += readUShort(buf, i)
            i += 2
        }
        if (length % 2 != 0) sum += (buf[offset + length - 1].toInt() and 0xFF) shl 8
        while (sum shr 16 != 0L) sum = (sum and 0xFFFF) + (sum shr 16)
        return (sum.inv() and 0xFFFF).toInt()
    }

    fun tcpChecksum(buf: ByteArray, ipOffset: Int, tcpOffset: Int, tcpLength: Int): Int {
        // pseudo header: src_ip (4) + dst_ip (4) + zero (1) + proto=6 (1) + tcp_len (2)
        val pseudo = ByteArray(12 + tcpLength)
        System.arraycopy(buf, ipOffset + 12, pseudo, 0, 4) // src ip
        System.arraycopy(buf, ipOffset + 16, pseudo, 4, 4) // dst ip
        pseudo[8] = 0
        pseudo[9] = 6 // TCP
        writeUShort(pseudo, 10, tcpLength)
        System.arraycopy(buf, tcpOffset, pseudo, 12, tcpLength)
        // zero out checksum field in copy
        pseudo[12 + 16] = 0
        pseudo[12 + 17] = 0
        return ipChecksum(pseudo, 0, pseudo.size)
    }

    fun buildTcpPacket(
        srcIp: ByteArray, srcPort: Int,
        dstIp: ByteArray, dstPort: Int,
        seq: Long, ack: Long,
        flags: Int, // SYN=0x02, ACK=0x10, FIN=0x01, RST=0x04, PSH=0x08
        payload: ByteArray = ByteArray(0),
        mss: Int = 0
    ): ByteArray {
        val optionsLen = if (mss > 0) 4 else 0
        val tcpHeaderLen = 20 + optionsLen
        val totalLen = 20 + tcpHeaderLen + payload.size
        val pkt = ByteArray(totalLen)

        // IP header
        pkt[0] = 0x45.toByte()         // version=4, ihl=5
        pkt[1] = 0
        writeUShort(pkt, 2, totalLen)
        writeUShort(pkt, 4, 0)          // id
        writeUShort(pkt, 6, 0x40_00)    // don't fragment
        pkt[8] = 64                      // TTL
        pkt[9] = 6                       // protocol TCP
        writeUShort(pkt, 10, 0)         // checksum (calc later)
        System.arraycopy(srcIp, 0, pkt, 12, 4)
        System.arraycopy(dstIp, 0, pkt, 16, 4)
        // IP checksum
        writeUShort(pkt, 10, ipChecksum(pkt, 0, 20))

        // TCP header
        val t = 20
        writeUShort(pkt, t, srcPort)
        writeUShort(pkt, t + 2, dstPort)
        writeUInt(pkt, t + 4, seq)
        writeUInt(pkt, t + 8, ack)
        val dataOffset = ((tcpHeaderLen / 4) shl 4)
        pkt[t + 12] = dataOffset.toByte()
        pkt[t + 13] = flags.toByte()
        writeUShort(pkt, t + 14, 65535) // window size
        writeUShort(pkt, t + 16, 0)     // checksum (calc later)
        writeUShort(pkt, t + 18, 0)     // urgent

        // MSS option
        if (mss > 0) {
            pkt[t + 20] = 2 // kind=MSS
            pkt[t + 21] = 4 // length
            writeUShort(pkt, t + 22, mss)
        }

        // payload
        if (payload.isNotEmpty()) System.arraycopy(payload, 0, pkt, 20 + tcpHeaderLen, payload.size)

        // TCP checksum
        val csum = tcpChecksum(pkt, 0, 20, tcpHeaderLen + payload.size)
        writeUShort(pkt, t + 16, csum)

        return pkt
    }
}
