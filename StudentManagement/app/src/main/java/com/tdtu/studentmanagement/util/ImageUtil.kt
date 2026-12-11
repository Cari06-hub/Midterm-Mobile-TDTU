package com.tdtu.studentmanagement.util

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Base64
import android.widget.ImageView
import androidx.core.content.ContextCompat
import androidx.exifinterface.media.ExifInterface
import com.tdtu.studentmanagement.R
import java.io.ByteArrayOutputStream
import kotlin.math.min

/**
 * Profile pictures are stored inside the user document as a small Base64 JPEG (~20–40 KB).
 * This keeps the project on the free Firebase plan (Cloud Storage now requires the paid Blaze plan)
 * and the picture is synced in realtime together with the rest of the profile.
 */
object ImageUtil {

    /** Reads an image, fixes its rotation, crops it to a square, resizes it and encodes it as Base64. */
    fun uriToBase64(context: Context, uri: Uri, maxSize: Int = 320): String {
        val resolver = context.contentResolver

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= maxSize && bounds.outHeight / (sample * 2) >= maxSize) {
            sample *= 2
        }

        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        var bitmap = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            ?: throw IllegalArgumentException("Cannot read this image")

        val rotation = try {
            resolver.openInputStream(uri)?.use { ExifInterface(it).rotationDegrees } ?: 0
        } catch (e: Exception) {
            0
        }
        if (rotation != 0) {
            val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
            bitmap = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        }

        val side = min(bitmap.width, bitmap.height)
        val square = Bitmap.createBitmap(bitmap, (bitmap.width - side) / 2, (bitmap.height - side) / 2, side, side)
        val scaled = if (side > maxSize) Bitmap.createScaledBitmap(square, maxSize, maxSize, true) else square

        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 80, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    fun base64ToBitmap(base64: String): Bitmap? = try {
        val bytes = Base64.decode(base64, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    } catch (e: Exception) {
        null
    }

    /** Shows the user's picture, or a default person icon when there is none. */
    fun loadAvatar(view: ImageView, base64: String) {
        val bitmap = if (base64.isNotEmpty()) base64ToBitmap(base64) else null
        if (bitmap != null) {
            view.setPadding(0, 0, 0, 0)
            view.imageTintList = null
            view.scaleType = ImageView.ScaleType.CENTER_CROP
            view.setImageBitmap(bitmap)
        } else {
            val pad = (view.layoutParams?.width ?: 0).coerceAtLeast(0) / 5
            view.setPadding(pad, pad, pad, pad)
            view.imageTintList = ColorStateList.valueOf(ContextCompat.getColor(view.context, R.color.primary))
            view.scaleType = ImageView.ScaleType.FIT_CENTER
            view.setImageResource(R.drawable.ic_profile)
        }
    }
}