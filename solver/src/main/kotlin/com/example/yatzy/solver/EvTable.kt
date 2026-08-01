package com.example.yatzy.solver

import java.io.DataOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Expected final score under optimal play for every reachable game state.
 *
 * A state is (categories already used, upper-section score capped at 63). The value
 * stored is the expected *additional* score from that point on, including the upper
 * bonus if it ends up being earned. There are 2^15 * 64 = 2,097,152 slots; the ones
 * that no legal game can reach are simply never read.
 */
class EvTable(val values: FloatArray) {

    init {
        require(values.size == SIZE) { "Expected $SIZE entries, got ${values.size}" }
    }

    /** Expected remaining score in state ([usedMask], [upperScore]). */
    fun ev(usedMask: Int, upperScore: Int): Float =
        values[(usedMask shl 6) or if (upperScore >= UPPER_BONUS_THRESHOLD) 63 else upperScore]

    /** Expected final score for a whole game played optimally from the start. */
    val expectedGameScore: Float get() = ev(0, 0)

    fun write(out: OutputStream) {
        val buffer = ByteBuffer.allocate(SIZE * 2).order(ByteOrder.LITTLE_ENDIAN)
        for (v in values) {
            val q = Math.round(v * QUANTIZATION_SCALE)
            buffer.putShort(q.coerceIn(0, 0xFFFF).toShort())
        }
        DataOutputStream(out).apply {
            writeInt(MAGIC)
            writeInt(FORMAT_VERSION)
            write(buffer.array())
            flush()
        }
    }

    companion object {
        const val SIZE = 32768 * 64
        const val QUANTIZATION_SCALE = 100f

        private const val MAGIC = 0x594B4556 // "YKEV"
        private const val FORMAT_VERSION = 1
        private const val HEADER_BYTES = 8

        fun read(input: InputStream): EvTable {
            val bytes = input.readBytes()
            if (bytes.size != HEADER_BYTES + SIZE * 2) {
                throw IOException("EV table is ${bytes.size} bytes, expected ${HEADER_BYTES + SIZE * 2}")
            }
            val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.BIG_ENDIAN)
            if (buffer.int != MAGIC) throw IOException("Not an EV table (bad magic)")
            val version = buffer.int
            if (version != FORMAT_VERSION) throw IOException("Unsupported EV table version $version")

            val shorts = buffer.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
            val values = FloatArray(SIZE)
            for (i in 0 until SIZE) {
                values[i] = (shorts.get(i).toInt() and 0xFFFF) / QUANTIZATION_SCALE
            }
            return EvTable(values)
        }
    }
}
