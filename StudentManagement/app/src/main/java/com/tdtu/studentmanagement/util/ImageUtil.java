package com.tdtu.studentmanagement.util;

import android.content.Context;
import android.content.ContentResolver;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.net.Uri;
import android.util.Base64;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.core.content.ContextCompat;
import androidx.exifinterface.media.ExifInterface;

import com.tdtu.studentmanagement.R;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * Profile pictures are stored inside the user document as a small Base64 JPEG (~20–40 KB).
 * This keeps the project on the free Firebase plan (Cloud Storage now requires the paid Blaze plan)
 * and the picture is synced in realtime together with the rest of the profile.
 */
public final class ImageUtil {

    private static final int MAX_SIZE = 320;

    private ImageUtil() {
    }

    /** Reads an image, fixes its rotation, crops it to a square, resizes it and encodes it as Base64. */
    public static String uriToBase64(Context context, Uri uri) throws IOException {
        ContentResolver resolver = context.getContentResolver();

        // 1) Read only the size, to load a smaller version of very large photos.
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream in = resolver.openInputStream(uri)) {
            BitmapFactory.decodeStream(in, null, bounds);
        }
        int sample = 1;
        while (bounds.outWidth / (sample * 2) >= MAX_SIZE && bounds.outHeight / (sample * 2) >= MAX_SIZE) {
            sample *= 2;
        }

        // 2) Decode the picture.
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = sample;
        Bitmap bitmap;
        try (InputStream in = resolver.openInputStream(uri)) {
            bitmap = BitmapFactory.decodeStream(in, null, options);
        }
        if (bitmap == null) throw new IOException("Cannot read this image");

        // 3) Photos from the camera are often stored sideways: rotate them using the EXIF data.
        int rotation = 0;
        try (InputStream in = resolver.openInputStream(uri)) {
            if (in != null) rotation = new ExifInterface(in).getRotationDegrees();
        } catch (Exception ignored) {
        }
        if (rotation != 0) {
            Matrix matrix = new Matrix();
            matrix.postRotate(rotation);
            bitmap = Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
        }

        // 4) Crop to a square in the middle and resize.
        int side = Math.min(bitmap.getWidth(), bitmap.getHeight());
        Bitmap square = Bitmap.createBitmap(bitmap,
                (bitmap.getWidth() - side) / 2, (bitmap.getHeight() - side) / 2, side, side);
        Bitmap scaled = side > MAX_SIZE
                ? Bitmap.createScaledBitmap(square, MAX_SIZE, MAX_SIZE, true)
                : square;

        // 5) JPEG -> Base64 text.
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        scaled.compress(Bitmap.CompressFormat.JPEG, 80, out);
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP);
    }

    public static Bitmap base64ToBitmap(String base64) {
        try {
            byte[] bytes = Base64.decode(base64, Base64.DEFAULT);
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
        } catch (Exception e) {
            return null;
        }
    }

    /** Shows the user's picture, or a default person icon when there is none. */
    public static void loadAvatar(ImageView view, String base64) {
        Bitmap bitmap = base64 != null && !base64.isEmpty() ? base64ToBitmap(base64) : null;
        if (bitmap != null) {
            view.setPadding(0, 0, 0, 0);
            view.setImageTintList(null);
            view.setScaleType(ImageView.ScaleType.CENTER_CROP);
            view.setImageBitmap(bitmap);
        } else {
            ViewGroup.LayoutParams params = view.getLayoutParams();
            int pad = Math.max(params == null ? 0 : params.width, 0) / 5;
            view.setPadding(pad, pad, pad, pad);
            view.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(view.getContext(), R.color.primary)));
            view.setScaleType(ImageView.ScaleType.FIT_CENTER);
            view.setImageResource(R.drawable.ic_profile);
        }
    }
}
