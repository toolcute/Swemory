package com.toolcute.swemory.image

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File

object AvatarStore {
    fun load(path: String?): Bitmap? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        if (!file.exists()) return null
        return BitmapFactory.decodeFile(file.absolutePath)
    }
}
