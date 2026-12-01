package com.toolcute.swemory.image

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.io.FileOutputStream

object AvatarStore {
    const val GRID = 16
    private const val SCALE = 16

    fun file(context: Context): File = File(context.filesDir, "avatars/pixel_avatar.png")

    fun save(context: Context, pixels: IntArray): String {
        require(pixels.size == GRID * GRID)
        val size = GRID * SCALE
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val all = IntArray(size * size)
        for (y in 0 until size) {
            for (x in 0 until size) {
                all[y * size + x] = pixels[(y / SCALE) * GRID + (x / SCALE)]
            }
        }
        bitmap.setPixels(all, 0, size, 0, 0, size, size)
        val target = file(context)
        target.parentFile?.mkdirs()
        FileOutputStream(target).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
        return target.absolutePath
    }

    fun load(path: String?): Bitmap? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        if (!file.exists()) return null
        return BitmapFactory.decodeFile(file.absolutePath)
    }

    fun loadGrid(path: String?): IntArray? {
        val bitmap = load(path) ?: return null
        val size = bitmap.width
        if (size <= 0) return null
        val cell = size / GRID
        val pixels = IntArray(GRID * GRID)
        for (y in 0 until GRID) {
            for (x in 0 until GRID) {
                pixels[y * GRID + x] = bitmap.getPixel(x * cell + cell / 2, y * cell + cell / 2)
            }
        }
        bitmap.recycle()
        return pixels
    }

    fun blank(): IntArray = IntArray(GRID * GRID) { 0x00000000 }

    fun defaultArt(): IntArray {
        val pixels = blank()
        val skin = 0xFFF2C9A8.toInt()
        val hair = 0xFF53382A.toInt()
        val shirt = 0xFFB9775B.toInt()
        val cheek = 0xFFE8A48E.toInt()
        val eye = 0xFF2B1B14.toInt()
        fun put(x: Int, y: Int, color: Int) {
            if (x in 0 until GRID && y in 0 until GRID) pixels[y * GRID + x] = color
        }
        for (y in 3..8) for (x in 4..11) put(x, y, skin)
        for (x in 4..11) {
            put(x, 2, hair)
            if (x in 5..10) put(x, 3, hair)
        }
        put(3, 4, hair); put(3, 5, hair); put(12, 4, hair); put(12, 5, hair)
        put(6, 5, eye); put(9, 5, eye)
        put(6, 7, cheek); put(9, 7, cheek)
        put(7, 8, 0xFFC9826B.toInt()); put(8, 8, 0xFFC9826B.toInt())
        for (y in 9..13) for (x in 4..11) put(x, y, shirt)
        for (x in 3..12) put(x, 14, shirt)
        put(7, 11, 0xFFF6E6D8.toInt()); put(8, 11, 0xFFF6E6D8.toInt())
        return pixels
    }
}
