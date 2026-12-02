package com.toolcute.swemory.util

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.core.content.FileProvider
import com.toolcute.swemory.image.VibeProcessor
import java.io.File
import java.io.FileOutputStream

object ShareHelper {

    fun shareMemory(
        context: Context,
        original: File,
        watermarked: File?,
        watermark: Boolean,
        vibeTitle: String,
    ) {
        val file = when {
            watermark && watermarked != null && watermarked.exists() -> watermarked
            watermark -> watermarkedCopy(context, original)
            else -> original
        }
        shareFile(context, file, "Воспоминание · $vibeTitle")
    }

    fun shareProfileCard(context: Context, bitmap: Bitmap, idWord: String) {
        val dir = File(context.cacheDir, "shared")
        dir.mkdirs()
        val file = File(dir, "swemory_profile_$idWord.png")
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        shareFile(context, file, "Мой профиль в Swemory")
    }

    fun openUrl(context: Context, url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    private fun shareFile(context: Context, file: File, text: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = if (file.extension.lowercase() == "png") "image/png" else "image/jpeg"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "$text\nby Swemory")
            clipData = ClipData.newRawUri("Swemory", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Поделиться"))
    }

    private fun watermarkedCopy(context: Context, original: File): File {
        val dir = File(context.cacheDir, "shared")
        dir.mkdirs()
        val target = File(dir, "sw_watermark_${System.currentTimeMillis()}.jpg")
        val bitmap = android.graphics.BitmapFactory.decodeFile(original.absolutePath) ?: return original
        val marked = VibeProcessor.withWatermark(context, bitmap)
        FileOutputStream(target).use { marked.compress(Bitmap.CompressFormat.JPEG, 88, it) }
        marked.recycle()
        bitmap.recycle()
        return target
    }
}
