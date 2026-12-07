package io.github.mobilforexe

import io.github.mobilforexe.engine.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class PeAnalyzerTest {
    private fun fakePe(machine: Int, subsystem: Int): ByteArray {
        val b = ByteBuffer.allocate(512).order(ByteOrder.LITTLE_ENDIAN)
        b.put(0, 'M'.code.toByte()); b.put(1, 'Z'.code.toByte())
        b.putInt(0x3C, 0x80)
        b.putInt(0x80, 0x00004550)
        b.putShort(0x84, machine.toShort())
        b.putShort(0x80 + 24 + 68, subsystem.toShort())
        return b.array()
    }

    @Test fun detects64BitGui() =
        assertEquals(PeInfo.Valid(Arch.X64, true), PeAnalyzer.analyze(fakePe(0x8664, 2).inputStream()))

    @Test fun detects32BitConsole() =
        assertEquals(PeInfo.Valid(Arch.X86, false), PeAnalyzer.analyze(fakePe(0x14C, 3).inputStream()))

    @Test fun rejectsNonExe() =
        assertTrue(PeAnalyzer.analyze("hello world, not an exe at all.....................................".byteInputStream()) is PeInfo.Invalid)
}
