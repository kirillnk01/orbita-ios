package ru.csho.diary.core

/** Minimal PNG encoder (RGBA, 8 bit) that works on every Kotlin target. */
object PngCodec {
    private val crcTable = IntArray(256) { n ->
        var c = n
        repeat(8) { c = if (c and 1 != 0) 0xEDB88320.toInt() xor (c ushr 1) else c ushr 1 }
        c
    }

    private fun crc32(data: ByteArray): Int {
        var c = -1
        for (b in data) c = crcTable[(c xor (b.toInt() and 0xFF)) and 0xFF] xor (c ushr 8)
        return c.inv()
    }

    private fun writeInt(target: ByteArray, offset: Int, value: Int) {
        target[offset] = (value ushr 24).toByte()
        target[offset + 1] = (value ushr 16).toByte()
        target[offset + 2] = (value ushr 8).toByte()
        target[offset + 3] = value.toByte()
    }

    private fun addChunk(out: MutableList<Byte>, type: String, payload: ByteArray) {
        val head = ByteArray(4)
        writeInt(head, 0, payload.size)
        out.addAll(head.toList())
        val typeBytes = type.encodeToByteArray()
        out.addAll(typeBytes.toList())
        out.addAll(payload.toList())
        val crcData = typeBytes + payload
        val crc = ByteArray(4)
        writeInt(crc, 0, crc32(crcData))
        out.addAll(crc.toList())
    }

    private fun zlibStored(data: ByteArray): ByteArray {
        val out = ArrayList<Byte>(data.size + 32)
        out.add(0x78.toByte())
        out.add(0x01.toByte())
        var off = 0
        while (off < data.size) {
            val len = minOf(65535, data.size - off)
            val last = off + len >= data.size
            out.add(if (last) 1.toByte() else 0.toByte())
            out.add((len and 0xFF).toByte())
            out.add((len ushr 8).toByte())
            out.add((len.inv() and 0xFF).toByte())
            out.add((len.inv() ushr 8).toByte())
            for (i in 0 until len) out.add(data[off + i])
            off += len
        }
        var a = 1
        var b = 0
        for (x in data) {
            a = (a + (x.toInt() and 0xFF)) % 65521
            b = (b + a) % 65521
        }
        out.add((b ushr 8).toByte())
        out.add(b.toByte())
        out.add((a ushr 8).toByte())
        out.add(a.toByte())
        return out.toByteArray()
    }

    fun encode(width: Int, height: Int, pixels: IntArray): ByteArray? {
        if (width <= 0 || height <= 0 || pixels.size < width * height) return null
        val stride = width * 4 + 1
        val raw = ByteArray(stride * height)
        var p = 0
        for (y in 0 until height) {
            val row = y * stride
            raw[row] = 0
            for (x in 0 until width) {
                val c = pixels[p++]
                val a = (c ushr 24) and 0xFF
                val r = (c ushr 16) and 0xFF
                val g = (c ushr 8) and 0xFF
                val bl = c and 0xFF
                val o = row + 1 + x * 4
                raw[o] = r.toByte()
                raw[o + 1] = g.toByte()
                raw[o + 2] = bl.toByte()
                raw[o + 3] = a.toByte()
            }
        }
        val out = ArrayList<Byte>(raw.size + 64)
        out.addAll(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A).toList())
        val ihdr = ByteArray(13)
        writeInt(ihdr, 0, width)
        writeInt(ihdr, 4, height)
        ihdr[8] = 8
        ihdr[9] = 6
        ihdr[10] = 0
        ihdr[11] = 0
        ihdr[12] = 0
        addChunk(out, "IHDR", ihdr)
        addChunk(out, "IDAT", zlibStored(raw))
        addChunk(out, "IEND", ByteArray(0))
        return out.toByteArray()
    }
}
