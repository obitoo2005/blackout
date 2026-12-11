package io.github.obitoo2005.blackout.vpn

import java.io.ByteArrayOutputStream
import java.util.Locale

internal data class DnsQuestion(
    val name: String,
    val type: Int,
    val questionEnd: Int,
)

/**
 * Minimal DNS wire-format helper. Blackout only needs to read the question of
 * an outgoing query and to synthesise a tiny sinkhole answer.
 */
internal object DnsPacket {
    private const val TYPE_A = 1
    private const val TYPE_AAAA = 28

    fun parseQuery(packet: ByteArray): DnsQuestion? {
        if (packet.size < 17) return null
        if (u16(packet, 4) == 0) return null
        var offset = 12
        val name = StringBuilder()
        while (true) {
            if (offset >= packet.size) return null
            val labelLength = packet[offset].toInt() and 0xFF
            offset += 1
            if (labelLength == 0) break
            if ((labelLength and 0xC0) != 0) return null
            if (labelLength > 63 || offset + labelLength > packet.size) return null
            if (name.isNotEmpty()) name.append('.')
            for (i in 0 until labelLength) {
                val value = packet[offset + i].toInt() and 0xFF
                name.append(if (value in 33..126) value.toChar() else '?')
            }
            offset += labelLength
            if (name.length > 253) return null
        }
        if (offset + 4 > packet.size) return null
        val type = u16(packet, offset)
        val qClass = u16(packet, offset + 2)
        if (qClass != 1) return null
        return DnsQuestion(
            name = name.toString().lowercase(Locale.ROOT),
            type = type,
            questionEnd = offset + 4,
        )
    }

    fun blockedResponse(query: ByteArray, question: DnsQuestion): ByteArray {
        val sinkhole = question.type == TYPE_A || question.type == TYPE_AAAA
        val answerCount = if (sinkhole) 1 else 0
        val rcode = if (sinkhole) 0 else 3 // NXDOMAIN for unusual query types

        val out = ByteArrayOutputStream(question.questionEnd + 32)
        writeHeader(out, query, rcode, answerCount)
        out.write(query, 12, question.questionEnd - 12)

        if (sinkhole) {
            out.write(0xC0)
            out.write(0x0C)
            writeU16(out, question.type)
            writeU16(out, 1)
            out.write(byteArrayOf(0, 0, 0, 60)) // 60 second TTL
            val dataLength = if (question.type == TYPE_A) 4 else 16
            writeU16(out, dataLength)
            repeat(dataLength) { out.write(0) }
        }
        return out.toByteArray()
    }

    fun servfailResponse(query: ByteArray, question: DnsQuestion): ByteArray {
        val out = ByteArrayOutputStream(question.questionEnd + 8)
        writeHeader(out, query, 2, 0)
        out.write(query, 12, question.questionEnd - 12)
        return out.toByteArray()
    }

    private fun writeHeader(
        out: ByteArrayOutputStream,
        query: ByteArray,
        rcode: Int,
        answerCount: Int,
    ) {
        val queryFlags = u16(query, 2)
        val flags = 0x8000 or // QR
            (queryFlags and 0x7800) or // opcode
            (queryFlags and 0x0100) or // RD
            0x0080 or // RA
            rcode
        writeU16(out, u16(query, 0))
        writeU16(out, flags)
        writeU16(out, 1) // QDCOUNT
        writeU16(out, answerCount)
        writeU16(out, 0) // NSCOUNT
        writeU16(out, 0) // ARCOUNT
    }

    private fun writeU16(out: ByteArrayOutputStream, value: Int) {
        out.write((value ushr 8) and 0xFF)
        out.write(value and 0xFF)
    }

    private fun u16(data: ByteArray, offset: Int): Int =
        ((data[offset].toInt() and 0xFF) shl 8) or (data[offset + 1].toInt() and 0xFF)
}
