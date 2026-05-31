package com.zapret.android.root

import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class IptablesManager @Inject constructor(private val rootShell: RootShell) {

    private val chain = "ZAPRET"
    private val qnum = 0

    suspend fun apply() {
        cleanup()
        rootShell.exec(
            // create chain
            "iptables -t mangle -N $chain 2>/dev/null || true",
            "ip6tables -t mangle -N $chain 2>/dev/null || true",
            // skip established connections
            "iptables -t mangle -A $chain -m conntrack --ctstate ESTABLISHED,RELATED -j RETURN",
            "ip6tables -t mangle -A $chain -m conntrack --ctstate ESTABLISHED,RELATED -j RETURN",
            // TCP 80, 443 to NFQUEUE
            "iptables -t mangle -A $chain -p tcp -m multiport --dports 80,443 -j NFQUEUE --queue-num $qnum --queue-bypass",
            "ip6tables -t mangle -A $chain -p tcp -m multiport --dports 80,443 -j NFQUEUE --queue-num $qnum --queue-bypass",
            // UDP 443 (QUIC/HTTP3) to NFQUEUE
            "iptables -t mangle -A $chain -p udp --dport 443 -j NFQUEUE --queue-num $qnum --queue-bypass",
            "ip6tables -t mangle -A $chain -p udp --dport 443 -j NFQUEUE --queue-num $qnum --queue-bypass",
            // attach to OUTPUT
            "iptables -t mangle -A OUTPUT -j $chain",
            "ip6tables -t mangle -A OUTPUT -j $chain"
        )
    }

    suspend fun cleanup() {
        rootShell.exec(
            "iptables -t mangle -D OUTPUT -j $chain 2>/dev/null || true",
            "ip6tables -t mangle -D OUTPUT -j $chain 2>/dev/null || true",
            "iptables -t mangle -F $chain 2>/dev/null || true",
            "ip6tables -t mangle -F $chain 2>/dev/null || true",
            "iptables -t mangle -X $chain 2>/dev/null || true",
            "ip6tables -t mangle -X $chain 2>/dev/null || true"
        )
    }
}
