package com.jisuanyusuiji.toolbox.tools.extra

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.max

/** 从 Uri 解码图片，自动处理 EXIF 旋转与超大图缩放。确保返回软件位图（可安全绘制到 PDF/Canvas）。 */
fun decodeImage(context: Context, uri: Uri, maxSize: Int = 4096): Bitmap? = try {
    var bmp: Bitmap? = null
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        bmp = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            val (w, h) = imageTarget(info.size.width, info.size.height, maxSize)
            decoder.setTargetSize(w, h)
            decoder.isMutableRequired = false
            // 关键：默认可能返回 HARDWARE 位图，软件画布（PDF 等）无法绘制，会报
            // "Software rendering doesn't support hardware bitmaps"
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.memorySizePolicy = ImageDecoder.MEMORY_POLICY_LOW_RAM
        }
    } else {
        val meta = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, meta) }
        val (w, h) = imageTarget(meta.outWidth, meta.outHeight, maxSize)
        val opts = BitmapFactory.Options()
        while (meta.outWidth / opts.inSampleSize > w || meta.outHeight / opts.inSampleSize > h) {
            opts.inSampleSize *= 2
        }
        context.contentResolver.openInputStream(uri)?.use { bmp = BitmapFactory.decodeStream(it, null, opts) }
        var orientation = ExifInterface.ORIENTATION_NORMAL
        try {
            context.contentResolver.openInputStream(uri)?.use { ins ->
                orientation = ExifInterface(ins).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            }
        } catch (_: Exception) {
        }
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> { matrix.postRotate(90f); matrix.postScale(-1f, 1f) }
            ExifInterface.ORIENTATION_TRANSVERSE -> { matrix.postRotate(-90f); matrix.postScale(-1f, 1f) }
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
        }
        if (!matrix.isIdentity && bmp != null) {
            bmp = Bitmap.createBitmap(bmp!!, 0, 0, bmp!!.width, bmp!!.height, matrix, true)
        }
    }
    bmp?.let { b ->
        // 双保险：任何情况下都返回软件位图（HARDWARE 位图无法绘制到 PDF/Canvas）
        val safe = if (b.config == Bitmap.Config.HARDWARE) {
            b.copy(Bitmap.Config.ARGB_8888, false)
        } else b
        if (max(safe.width, safe.height) > maxSize) {
            val scale = maxSize.toFloat() / max(safe.width, safe.height)
            Bitmap.createScaledBitmap(safe, (safe.width * scale).toInt(), (safe.height * scale).toInt(), true)
        } else safe
    }
} catch (_: Exception) { null }

/** 保存结果，用于转换后预览/打开/分享。 */
data class SavedMedia(val message: String, val uri: Uri?, val file: File?, val mimeType: String)

fun saveMedia(context: Context, bytes: ByteArray, mimeType: String, displayName: String): SavedMedia {
    val isAudio = mimeType.startsWith("audio/")
    val isVideo = mimeType.startsWith("video/")
    val isImage = mimeType.startsWith("image/")
    val subDir = when {
        isAudio -> Environment.DIRECTORY_MUSIC
        isVideo -> Environment.DIRECTORY_MOVIES
        isImage -> Environment.DIRECTORY_PICTURES
        // PDF、PPT、Word、压缩包等统一放 Documents，走 Files 集合，避免 MIME 与集合不匹配
        else -> Environment.DIRECTORY_DOCUMENTS
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
            put(MediaStore.MediaColumns.RELATIVE_PATH, "$subDir/Toolbox")
        }
        val collection = when {
            isAudio -> MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            isVideo -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            isImage -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            else -> MediaStore.Files.getContentUri("external")
        }
        val uri = context.contentResolver.insert(collection, values)
        return if (uri == null) {
            SavedMedia("保存失败：无法创建媒体文件", null, null, mimeType)
        } else {
            val resolver = context.contentResolver
            try {
                checkNotNull(resolver.openOutputStream(uri)) { "无法打开输出文件" }.use { it.write(bytes) }
                val ready = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
                check(resolver.update(uri, ready, null, null) > 0) { "无法完成保存" }
                SavedMedia("已保存到 $subDir/Toolbox", uri, null, mimeType)
            } catch (e: Exception) {
                runCatching { resolver.delete(uri, null, null) }
                SavedMedia("保存失败：${e.message}", null, null, mimeType)
            }
        }
    } else {
        val dir = context.getExternalFilesDir(subDir)
        val file = File(dir, displayName)
        file.outputStream().use { it.write(bytes) }
        return SavedMedia("已保存：${file.absolutePath}", null, file, mimeType)
    }
}

fun saveBitmapMedia(
    context: Context,
    bitmap: Bitmap,
    mimeType: String,
    format: Bitmap.CompressFormat,
    quality: Int = 90,
    displayName: String
): SavedMedia {
    val bytes = ByteArrayOutputStream()
    bitmap.compress(format, quality, bytes)
    return saveMedia(context, bytes.toByteArray(), mimeType, displayName)
}

/** 打开已保存的文件。 */
fun openMedia(context: Context, saved: SavedMedia) {
    try {
        val intent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
            if (saved.uri != null) {
                setDataAndType(saved.uri, saved.mimeType)
            } else if (saved.file != null) {
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    saved.file
                )
                setDataAndType(uri, saved.mimeType)
            } else return
            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
    }
}

/** 打开文件所在位置（尽力而为：优先用系统文件管理器打开目录）。 */
fun openContainingFolder(context: Context, saved: SavedMedia) {
    val relative = when {
        saved.mimeType.contains("pdf") -> "Documents/Toolbox"
        saved.mimeType.startsWith("audio") -> "Music/Toolbox"
        saved.mimeType.startsWith("video") -> "Movies/Toolbox"
        else -> "Pictures/Toolbox"
    }
    try {
        val docId = "primary:" + relative
        val uri = android.net.Uri.parse("content://com.android.externalstorage.documents/document/$docId")
        val intent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "vnd.android.document/directory")
            addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        // 找不到文件管理器时退化为打开文件
        openMedia(context, saved)
    }
}

/** 分享已保存的文件。 */
fun shareMedia(context: Context, saved: SavedMedia) {
    try {
        val uri = when {
            saved.uri != null -> saved.uri
            saved.file != null -> FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                saved.file
            )
            else -> return
        }
        val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
            type = saved.mimeType
            putExtra(android.content.Intent.EXTRA_STREAM, uri)
            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(android.content.Intent.createChooser(intent, "分享文件"))
    } catch (_: Exception) {
    }
}

/** 保存 Bitmap 到相册（API 29+ 走 MediaStore，低版本存应用图片目录）。 */
fun saveBitmapToGallery(
    context: Context,
    bitmap: Bitmap,
    mimeType: String,
    format: Bitmap.CompressFormat,
    quality: Int = 90,
    displayName: String
): String = saveBitmapMedia(context, bitmap, mimeType, format, quality, displayName).message

/** 保存字节（如 PDF、PPTX）到系统文件目录或应用目录。 */
fun saveBytesToGallery(context: Context, bytes: ByteArray, mimeType: String, displayName: String): String =
    saveMedia(context, bytes, mimeType, displayName).message

internal fun imageTarget(width: Int, height: Int, limit: Int): Pair<Int, Int> {
    require(width > 0 && height > 0 && limit > 0)
    val scale = minOf(1.0, limit.toDouble() / max(width, height), kotlin.math.sqrt(16_000_000.0 / width / height))
    return max(1, (width * scale).toInt()) to max(1, (height * scale).toInt())
}

/** 分享文件（FileProvider）。 */
fun shareFile(context: Context, file: File, mimeType: String) {
    try {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(android.content.Intent.EXTRA_STREAM, uri)
            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(android.content.Intent.createChooser(intent, "分享文件"))
    } catch (_: Exception) {
    }
}

/** 手动编码 24 位 BMP（Android 不提供 BMP 输出）。 */
fun encodeBmp(bitmap: Bitmap): ByteArray {
    val w = bitmap.width
    val h = bitmap.height
    val rowSize = (w * 3 + 3) / 4 * 4
    val dataSize = rowSize * h
    val fileSize = 54 + dataSize
    val out = ByteBuffer.allocate(fileSize).order(ByteOrder.LITTLE_ENDIAN)
    out.put('B'.code.toByte()).put('M'.code.toByte())
    out.putInt(fileSize)
    out.putShort(0).putShort(0)
    out.putInt(54)
    out.putInt(40)
    out.putInt(w).putInt(h)
    out.putShort(1)
    out.putShort(24)
    out.putInt(0)
    out.putInt(dataSize)
    out.putInt(2835).putInt(2835)
    out.putInt(0).putInt(0)
    val pixels = IntArray(w * h)
    bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
    for (y in h - 1 downTo 0) {
        for (x in 0 until w) {
            val p = pixels[y * w + x]
            out.put((p and 0xFF).toByte())
            out.put(((p shr 8) and 0xFF).toByte())
            out.put(((p shr 16) and 0xFF).toByte())
        }
        for (pad in 0 until rowSize - w * 3) out.put(0)
    }
    return out.array()
}

/** 手动编码未压缩 RGB TIFF（Little-Endian）。 */
fun encodeTiff(bitmap: Bitmap): ByteArray {
    val w = bitmap.width
    val h = bitmap.height
    val pixels = IntArray(w * h)
    bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
    val imageData = ByteArray(w * h * 3)
    var p = 0
    for (i in 0 until w * h) {
        val c = pixels[i]
        imageData[p++] = (c and 0xFF).toByte()
        imageData[p++] = ((c shr 8) and 0xFF).toByte()
        imageData[p++] = ((c shr 16) and 0xFF).toByte()
    }

    val headerSize = 8
    val entryCount = 11
    val ifdSize = 2 + entryCount * 12 + 4
    val extraDataSize = 6 + 8 + 8          // BitsPerSample + XResolution + YResolution
    val dataOffset = headerSize + ifdSize
    val imageOffset = dataOffset + extraDataSize
    val total = imageOffset + imageData.size
    val buf = ByteBuffer.allocate(total).order(ByteOrder.LITTLE_ENDIAN)
    buf.put('I'.code.toByte()).put('I'.code.toByte())
    buf.putShort(42)
    buf.putInt(8)
    buf.putShort(entryCount.toShort())

    fun entry(tag: Int, type: Int, count: Int, value: Int) {
        buf.putShort(tag.toShort())
        buf.putShort(type.toShort())
        buf.putInt(count)
        buf.putInt(value)
    }

    entry(256, 4, 1, w)                 // ImageWidth
    entry(257, 4, 1, h)                 // ImageLength
    entry(258, 3, 3, dataOffset)        // BitsPerSample 8,8,8
    entry(259, 3, 1, 1)                 // Compression = none
    entry(262, 3, 1, 2)                 // Photometric = RGB
    entry(273, 4, 1, imageOffset)       // StripOffsets
    entry(277, 3, 1, 3)                 // SamplesPerPixel
    entry(278, 4, 1, h)                 // RowsPerStrip
    entry(279, 4, 1, imageData.size)    // StripByteCounts
    entry(282, 5, 1, dataOffset + 6)    // XResolution 72/1
    entry(283, 5, 1, dataOffset + 14)   // YResolution 72/1
    buf.putInt(0)                       // next IFD

    buf.putShort(8).putShort(8).putShort(8)
    buf.putInt(72).putInt(1)
    buf.putInt(72).putInt(1)
    buf.put(imageData)
    return buf.array()
}
