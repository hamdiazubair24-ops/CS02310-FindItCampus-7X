package com.ijma.finditcampus;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import android.util.Base64;

/** Compresses report photos before Firestore upload. Target is <= 420 KB per JPEG. */
public final class PhotoCompressor {
    private static final int MAX_BYTES = 420 * 1024;
    private PhotoCompressor() { }

    public static String toBase64(Context context, Uri uri) throws Exception {
        // Photos already saved with the report are reused without losing quality.
        String fileName = uri.getLastPathSegment();
        if ("file".equals(uri.getScheme()) && fileName != null && fileName.startsWith("saved_")) {
            try (InputStream in = context.getContentResolver().openInputStream(uri)) {
                ByteArrayOutputStream copy = new ByteArrayOutputStream();
                byte[] buffer = new byte[8192];
                int read;
                while ((read = in.read(buffer)) != -1) copy.write(buffer, 0, read);
                return Base64.encodeToString(copy.toByteArray(), Base64.NO_WRAP);
            }
        }
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            BitmapFactory.decodeStream(in, null, bounds);
        }
        int sample = 1;
        while (bounds.outWidth / sample > 1280 || bounds.outHeight / sample > 1280) sample *= 2;
        Bitmap bitmap;
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = sample;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            bitmap = BitmapFactory.decodeStream(in, null, options);
        }
        if (bitmap == null) throw new IllegalArgumentException("This image could not be read.");
        int degrees = 0;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            int orientation = new ExifInterface(in).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            if (orientation == ExifInterface.ORIENTATION_ROTATE_90) degrees = 90;
            else if (orientation == ExifInterface.ORIENTATION_ROTATE_180) degrees = 180;
            else if (orientation == ExifInterface.ORIENTATION_ROTATE_270) degrees = 270;
        } catch (java.io.IOException ignored) { }
        if (degrees != 0) {
            Matrix matrix = new Matrix();
            matrix.postRotate(degrees);
            bitmap = Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
        }
        byte[] bytes = null;
        for (int quality = 82; quality >= 42; quality -= 8) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out);
            bytes = out.toByteArray();
            if (bytes.length <= MAX_BYTES) break;
        }
        bitmap.recycle();
        if (bytes == null || bytes.length > MAX_BYTES)
            throw new IllegalArgumentException("Photo is too large. Please choose a smaller image.");
        return Base64.encodeToString(bytes, Base64.NO_WRAP);
    }
}
