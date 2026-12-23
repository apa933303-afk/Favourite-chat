package com.github.markpairdha.whatsapp;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

public class ImageCompressorHelper {
    public static Uri compressToCache(Context ctx, Uri sourceUri) {
        try {
            InputStream is = ctx.getContentResolver().openInputStream(sourceUri);
            Bitmap bmp = BitmapFactory.decodeStream(is);
            if (bmp == null) return sourceUri;
            int maxDim = 1080;
            int w = bmp.getWidth(), h = bmp.getHeight();
            if (w > maxDim || h > maxDim) {
                float ratio = Math.min((float) maxDim / w, (float) maxDim / h);
                bmp = Bitmap.createScaledBitmap(bmp, Math.round(w * ratio), Math.round(h * ratio), true);
            }
            File out = new File(ctx.getCacheDir(), "cmp_" + System.currentTimeMillis() + ".jpg");
            FileOutputStream fos = new FileOutputStream(out);
            bmp.compress(Bitmap.CompressFormat.JPEG, 82, fos);
            fos.close();
            return Uri.fromFile(out);
        } catch (Exception e) {
            return sourceUri;
        }
    }
}
