package com.example.myapplication

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object ImageStore {
    fun saveToInternal(ctx: Context, src: Uri): String {
        val dir = File(ctx.filesDir, "avatars")
        if (!dir.exists()) dir.mkdirs()

        val filename = "${UUID.randomUUID()}.jpg"
        val dst = File(dir, filename)

        ctx.contentResolver.openInputStream(src).use { input ->
            FileOutputStream(dst).use { out ->
                if (input != null) input.copyTo(out)
            }
        }
        return dst.absolutePath
    }
}
