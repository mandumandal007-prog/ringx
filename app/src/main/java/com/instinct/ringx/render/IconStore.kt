package com.instinct.ringx.render

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.io.FileOutputStream

object IconStore {

    private val cache = HashMap<String, Bitmap>()

    fun load(path: String?): Bitmap? {
        if (path.isNullOrBlank()) return null
        cache[path]?.let { return it }
        return runCatching {
            BitmapFactory.decodeFile(path)?.also { cache[path] = it }
        }.getOrNull()
    }

    fun saveDrawing(context: Context, bitmap: Bitmap): String {
        val dir = File(context.filesDir, "icons")
        if (!dir.exists()) dir.mkdirs()
        val file = File(dir, "icon_" + System.currentTimeMillis() + ".png")
        FileOutputStream(file).use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
        cache[file.absolutePath] = bitmap
        return file.absolutePath
    }

    fun clearCache() = cache.clear()
}
