package io.github.mobilforexe.engine

import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

enum class Arch(val label: String) { X86("32 bit"), X64("64 bit"), ARM64("ARM64"), UNKNOWN("bilinmiyor") }

sealed interface PeInfo {
    data class Valid(val arch: Arch, val isGui: Boolean) : PeInfo
    data class Invalid(val reason: String) : PeInfo
}

/** Reads the DOS/PE headers of a Windows executable to find its architecture and subsystem. */
object PeAnalyzer {
    private const val HEADER_BYTES = 4096

    fun analyze(input: InputStream): PeInfo {
        val bytes = input.readNBytesCompat(HEADER_BYTES)
        if (bytes.size < 0x40 || bytes[0] != 'M'.code.toByte() || bytes[1] != 'Z'.code.toByte()) {
            return PeInfo.Invalid("Windows programı değil (MZ imzası yok)")
        }
        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val peOffset = buf.getInt(0x3C)
        if (peOffset < 0 || peOffset + 0x5E > bytes.size) return PeInfo.Invalid("PE başlığı okunamadı")
        if (buf.getInt(peOffset) != 0x00004550) return PeInfo.Invalid("PE imzası yok (eski DOS programı olabilir)")
        val arch = when (buf.getShort(peOffset + 4).toInt() and 0xFFFF) {
            0x014C -> Arch.X86
            0x8664 -> Arch.X64
            0xAA64 -> Arch.ARM64
            else -> Arch.UNKNOWN
        }
        // Optional header starts at peOffset + 24; subsystem is at offset 68 in both PE32 and PE32+.
        val subsystem = buf.getShort(peOffset + 24 + 68).toInt() and 0xFFFF
        return PeInfo.Valid(arch, isGui = subsystem == 2)
    }

    private fun InputStream.readNBytesCompat(n: Int): ByteArray {
        val out = ByteArray(n)
        var read = 0
        while (read < n) {
            val r = read(out, read, n - read)
            if (r < 0) break
            read += r
        }
        return out.copyOf(read)
    }
}
