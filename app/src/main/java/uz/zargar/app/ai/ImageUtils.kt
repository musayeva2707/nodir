package uz.zargar.app.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.Base64
import java.io.ByteArrayOutputStream

/** A picked or captured image, ready to show and to send. */
class PickedImage(val bitmap: Bitmap, val input: ImageInput)

object ImageUtils {
    private const val MAX_SIDE = 1024
    const val MAX_BYTES = 10L * 1024 * 1024

    /** Decode (JPG, PNG or HEIC), shrink to at most 1024 px and encode as JPEG for the API. */
    fun load(context: Context, uri: Uri): PickedImage? = runCatching {
        val size = context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
        if (size > MAX_BYTES) return null
        val bitmap = if (Build.VERSION.SDK_INT >= 28) {
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val w = info.size.width; val h = info.size.height
                val scale = minOf(1f, MAX_SIDE.toFloat() / maxOf(w, h))
                decoder.setTargetSize((w * scale).toInt().coerceAtLeast(1), (h * scale).toInt().coerceAtLeast(1))
            }
        } else {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_SIDE) sample *= 2
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            } ?: return null
        }
        fromBitmap(bitmap)
    }.getOrNull()

    fun fromBitmap(source: Bitmap): PickedImage {
        val scale = minOf(1f, MAX_SIDE.toFloat() / maxOf(source.width, source.height))
        val bmp = if (scale < 1f) Bitmap.createScaledBitmap(source, (source.width * scale).toInt(), (source.height * scale).toInt(), true) else source
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, 85, out)
        return PickedImage(bmp, ImageInput(Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)))
    }

    /** Rotate a picked image a quarter turn (A-02 "crop and rotate"). */
    fun rotate(img: PickedImage): PickedImage {
        val m = android.graphics.Matrix().apply { postRotate(90f) }
        return fromBitmap(Bitmap.createBitmap(img.bitmap, 0, 0, img.bitmap.width, img.bitmap.height, m, true))
    }

    /** Centre-crop to a square, for sketches photographed with lots of table around them. */
    fun cropSquare(img: PickedImage): PickedImage {
        val b = img.bitmap
        val side = minOf(b.width, b.height)
        return fromBitmap(Bitmap.createBitmap(b, (b.width - side) / 2, (b.height - side) / 2, side, side))
    }
}
