package dev.albumshot.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.FileOutputStream

fun decodeExifOrientedBitmap(file: File): Bitmap? {
    val bitmap = BitmapFactory.decodeFile(file.path) ?: return null
    val orientation = ExifInterface(file).getAttributeInt(
        ExifInterface.TAG_ORIENTATION,
        ExifInterface.ORIENTATION_NORMAL,
    )
    val matrix = Matrix()

    when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
        ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
        ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
        ExifInterface.ORIENTATION_TRANSPOSE -> {
            matrix.postRotate(90f)
            matrix.postScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_TRANSVERSE -> {
            matrix.postRotate(270f)
            matrix.postScale(-1f, 1f)
        }
        else -> return bitmap
    }

    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true).also {
        if (it != bitmap) bitmap.recycle()
    }
}

fun createExifNormalizedJpeg(context: Context, source: File): File {
    val bitmap = decodeExifOrientedBitmap(source)
        ?: throw IllegalStateException("写真データを読み込めませんでした")
    val uploadDir = File(context.cacheDir, "albumshot-upload").apply { mkdirs() }
    val uploadFile = File(uploadDir, source.name)

    FileOutputStream(uploadFile).use { output ->
        if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 95, output)) {
            throw IllegalStateException("アップロード用写真の作成に失敗しました")
        }
    }
    bitmap.recycle()

    ExifInterface(uploadFile).apply {
        setAttribute(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL.toString(),
        )
        saveAttributes()
    }

    return uploadFile
}
