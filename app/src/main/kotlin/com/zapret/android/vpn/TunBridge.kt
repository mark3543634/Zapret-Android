package com.zapret.android.vpn

import android.util.Log
import kotlinx.coroutines.*
import android.os.ParcelFileDescriptor
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.ConcurrentHashMap

class TunBridge(
    private val vpnFd: ParcelFileDescriptor,
    private val socksPort: Int,
    private val protect: (Socket) -> Boolean,
    private val onLog: (String) -> Unit
) {
    private val TAG = "TunBridge"
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val sessions = ConcurrentHashMap<String, TcpSession>()

    fun start() {
        scope.launch { runReadLoop() }
    }

    fun stop() {
        sessions.values.forEach { it.close() }
        sessions.clear()
        scope.cancel()
    }

    private suspend fun runReadLoop() {
        val input = FileInputStream(vpnFd.fileDescriptor)
        val output = FileOutputStream(vpnFd.fileDescriptor)
        val buf = ByteArray(32767)

        while (currentCoroutineContext().isActive) {
            val len = try { input.read(buf) } catch (e: Exception) { break }
            if (len <= 0) continue

            val pkt = buf.copyOf(len)
            handlePacket(pkt, output)
        }
    }

    private fun handlePacket(pkt: ByteArray, out: OutputStream) {
        if (pkt.size < 20) return
        val version = (pkt[0].toInt() and 0xFF) shr 4
        if (version != 4) return // IPv4 only

        val proto = pkt[9].toInt() and 0xFF
        if (proto != 6) return // TCP only

        val ihl = (pkt[0].toInt() and 0x0F) * 4
        if (pkt.size < ihl + 20) return

        val srcIp = pkt.copyOfRange(12, 16)
        val dstIp = pkt.copyOfRange(16, 20)
        val srcPort = PacketUtil.readUShort(pkt, ihl)
        val dstPort = PacketUtil.readUShort(pkt, ihl + 2)
        val seqNum = PacketUtil.readUInt(pkt, ihl + 4)
        val ackNum = PacketUtil.readUInt(pkt, ihl + 8)
        val dataOffset = ((pkt[ihl + 12].toInt() and 0xFF) shr 4) * 4
        val flags = pkt[ihl + 13].toInt() and 0xFF

        val SYN = 0x02; val ACK = 0x10; val FIN = 0x01; val RST = 0x04; val PSH = 0x08

        val dataStart = ihl + dataOffset
        val payload = if (pkt.size > dataStart) pkt.copyOfRange(dataStart, pkt.size) else ByteArray(0)

        val sessionKey = "${srcIp.toHex()}:$srcPort-${dstIp.toHex()}:$dstPort"

        if (flags and SYN != 0 && flags and ACK == 0) {
            // New connection
            val session = TcpSession(
                clientIp = srcIp, clientPort = srcPort,
                serverIp = dstIp, serverPort = dstPort,
                clientIsn = seqNum,
                tunOut = out,
                protect = protect,
                socksPort = socksPort,
                onLog = onLog
            )
            sessions[sessionKey] = session
            session.handleSyn(seqNum)
            scope.launch { session.connectSocks() }

        } else {
            val session = sessions[sessionKey] ?: return

            if (flags and RST != 0) {
                session.close()
                sessions.remove(sessionKey)
                return
            }

            if (flags and FIN != 0) {
                session.handleFin(seqNum)
                sessions.remove(sessionKey)
                return
            }

            if (payload.isNotEmpty()) {
                session.handleData(seqNum, payload)
            }
        }
    }

    private fun ByteArray.toHex() = joinToString("") { "%02x".format(it) }
}

class TcpSession(
    private val clientIp: ByteArray,
    private val clientPort: Int,
    private val serverIp: ByteArray,
    private val serverPort: Int,
    private val clientIsn: Long,
    private val tunOut: OutputStream,
    private val protect: (Socket) -> Boolean,
    private val socksPort: Int,
    private val onLog: (String) -> Unit
) {
    private val TAG = "TcpSession"
    private var serverIsn = 1000L
    private var serverSeq = serverIsn + 1
    private var clientSeq = clientIsn + 1
    private var sock: Socket? = null
    private var connected = false
    private val pendingData = mutableListOf<ByteArray>()
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    fun handleSyn(clientSeq: Long) {
        sendToTun(
            seq = serverIsn,
            ack = clientSeq + 1,
            flags = 0x12, // SYN+ACK
            mss = 1400
        )
        this.clientSeq = clientSeq + 1
        serverSeq = serverIsn + 1
    }

    suspend fun connectSocks() {
        try {
            val s = Socket()
            protect(s)
            s.connect(InetSocketAddress("127.0.0.1", socksPort), 5000)
            s.soTimeout = 0

            // SOCKS5 handshake
            val out = s.getOutputStream()
            val inp = s.getInputStream()

            // greeting: VER=5, NMETHODS=1, METHOD=0 (no auth)
            out.write(byteArrayOf(5, 1, 0))
            val resp = ByteArray(2)
            inp.read(resp)
            if (resp[0] != 5.toByte() || resp[1] != 0.toByte()) {
                s.close(); return
            }

            // CONNECT request
            val dstAddr = InetAddress.getByAddress(serverIp).address
            val req = ByteArray(10)
            req[0] = 5; req[1] = 1; req[2] = 0; req[3] = 1 // IPv4
            System.arraycopy(dstAddr, 0, req, 4, 4)
            req[8] = ((serverPort shr 8) and 0xFF).toByte()
            req[9] = (serverPort and 0xFF).toByte()
            out.write(req)

            val reply = ByteArray(10)
            inp.read(reply)
            if (reply[1] != 0.toByte()) {
                s.close(); return
            }

            sock = s
            connected = true

            // Send any pending data
            synchronized(pendingData) {
                pendingData.forEach { out.write(it) }
                pendingData.clear()
            }

            // Read loop: forward server → TUN
            scope.launch { readFromSocks(inp) }

        } catch (e: Exception) {
            Log.d(TAG, "SOCKS5 connect error: ${e.message}")
            sendRst()
        }
    }

    private suspend fun readFromSocks(inp: java.io.InputStream) {
        val buf = ByteArray(4096)
        try {
            while (true) {
                val n = inp.read(buf)
                if (n <= 0) break
                val data = buf.copyOf(n)
                sendToTun(seq = serverSeq, ack = clientSeq, flags = 0x18, payload = data) // PSH+ACK
                serverSeq += n
            }
        } catch (e: Exception) {
            Log.d(TAG, "Read from socks ended: ${e.message}")
        } finally {
            sendFin()
        }
    }

    fun handleData(seq: Long, data: ByteArray) {
        clientSeq = seq + data.size
        val out = sock?.getOutputStream()
        if (out != null && connected) {
            try {
                out.write(data)
                sendAck()
            } catch (e: Exception) {
                Log.d(TAG, "Write to socks error: ${e.message}")
            }
        } else {
            synchronized(pendingData) { pendingData.add(data) }
            sendAck()
        }
    }

    fun handleFin(seq: Long) {
        clientSeq = seq + 1
        sendToTun(seq = serverSeq, ack = clientSeq, flags = 0x11) // FIN+ACK
        close()
    }

    private fun sendAck() = sendToTun(seq = serverSeq, ack = clientSeq, flags = 0x10)

    private fun sendFin() = sendToTun(seq = serverSeq, ack = clientSeq, flags = 0x11)

    private fun sendRst() = sendToTun(seq = serverSeq, ack = clientSeq, flags = 0x04)

    private fun sendToTun(seq: Long, ack: Long, flags: Int, payload: ByteArray = ByteArray(0), mss: Int = 0) {
        try {
            val pkt = PacketUtil.buildTcpPacket(
                srcIp = serverIp, srcPort = serverPort,
                dstIp = clientIp, dstPort = clientPort,
                seq = seq, ack = ack, flags = flags,
                payload = payload, mss = mss
            )
            synchronized(tunOut) { tunOut.write(pkt) }
        } catch (e: Exception) {
            Log.d(TAG, "Write to TUN error: ${e.message}")
        }
    }

    fun close() {
        scope.cancel()
        try { sock?.close() } catch (_: Exception) {}
        sock = null
        connected = false
    }
}
