package com.gymtrack.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.util.UUID

/** Guarda as fotos de progresso no armazenamento interno do app (privado, não vai para a galeria). */
class PhotoStore(private val context: Context, private val folder: String = "progress") {
    val dir: File get() = File(context.filesDir, folder).apply { mkdirs() }

    fun file(name: String) = File(dir, name)

    /** Arquivo temporário + URI para a câmera gravar a foto. */
    fun newCameraTarget(): Pair<File, Uri> {
        val f = File(File(context.cacheDir, "camera").apply { mkdirs() }, "cam_${UUID.randomUUID()}.jpg")
        return f to FileProvider.getUriForFile(context, "${context.packageName}.files", f)
    }

    /** Copia a imagem do [uri], reduzindo para no máximo [maxSide] px e corrigindo a rotação. Retorna o nome do arquivo. */
    fun import(uri: Uri, maxSide: Int = 1600): String? = runCatching {
        val cr = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0) return null
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2
        var bmp = cr.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return null
        val rotation = cr.openInputStream(uri)?.use {
            when (ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } ?: 0f
        val scale = maxSide.toFloat() / maxOf(bmp.width, bmp.height)
        if (rotation != 0f || scale < 1f) {
            val m = Matrix().apply { if (scale < 1f) postScale(scale, scale); postRotate(rotation) }
            bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
        }
        save(bmp)
    }.getOrNull()

    fun save(bmp: Bitmap): String {
        val name = "p_${UUID.randomUUID()}.jpg"
        file(name).outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 85, it) }
        return name
    }

    fun delete(name: String) { file(name).delete() }

    fun exists(name: String) = file(name).exists()

    fun write(name: String, bytes: ByteArray) { file(name).writeBytes(bytes) }

    fun names(): List<String> = dir.listFiles()?.map { it.name } ?: emptyList()

    /** Bytes para enviar à nuvem: cada foto precisa caber num documento (< 1 MB). */
    fun cloudBytes(name: String, limit: Int = 900_000): ByteArray? {
        val f = file(name)
        if (!f.exists()) return null
        val raw = f.readBytes()
        if (raw.size <= limit) return raw
        var bmp = BitmapFactory.decodeByteArray(raw, 0, raw.size) ?: return null
        var quality = 80
        while (true) {
            val scale = 1200f / maxOf(bmp.width, bmp.height)
            if (scale < 1f) bmp = Bitmap.createScaledBitmap(bmp, (bmp.width * scale).toInt(), (bmp.height * scale).toInt(), true)
            val out = java.io.ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.JPEG, quality, out)
            if (out.size() <= limit || quality <= 40) return out.toByteArray()
            quality -= 15
        }
    }
}
