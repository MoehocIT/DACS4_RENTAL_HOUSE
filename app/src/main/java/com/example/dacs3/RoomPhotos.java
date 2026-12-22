package com.example.dacs3;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;
import android.util.LruCache;
import android.widget.ImageView;
import java.lang.ref.WeakReference;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Displays optional JPEG photos shared by the website. */
public final class RoomPhotos {
    private static final String PREFIX = "data:image/jpeg;base64,";
    private static final ExecutorService WORKERS = Executors.newFixedThreadPool(2);
    private static final LruCache<String, Bitmap> CACHE = new LruCache<String, Bitmap>(16 * 1024 * 1024) {
        @Override protected int sizeOf(String key, Bitmap bitmap) { return bitmap.getByteCount(); }
    };

    private RoomPhotos() { }

    public static boolean hasPhoto(House house) {
        String data = house.getImageData();
        return data != null && data.length() > PREFIX.length() && data.length() <= 200000 && data.startsWith(PREFIX);
    }

    public static void bind(ImageView view, House house) {
        view.setTag(null);
        view.setImageResource(house.getImageResId());
        if (!hasPhoto(house)) return;
        String data = house.getImageData();
        String key = house.getId() + ":" + data.hashCode() + ":" + data.length();
        view.setTag(key);
        Bitmap cached = CACHE.get(key);
        if (cached != null) {
            view.setImageBitmap(cached);
            return;
        }
        WeakReference<ImageView> reference = new WeakReference<>(view);
        WORKERS.execute(() -> {
            Bitmap bitmap = decode(data);
            if (bitmap == null) return;
            CACHE.put(key, bitmap);
            ImageView target = reference.get();
            if (target != null) target.post(() -> {
                if (key.equals(target.getTag())) target.setImageBitmap(bitmap);
            });
        });
    }

    static Bitmap decode(String data) {
        try {
            byte[] bytes = Base64.decode(data.substring(PREFIX.length()), Base64.DEFAULT);
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(bytes, 0, bytes.length, bounds);
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inSampleSize = 1;
            while (bounds.outWidth / options.inSampleSize > 1024 || bounds.outHeight / options.inSampleSize > 1024) {
                options.inSampleSize *= 2;
            }
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.length, options);
        } catch (RuntimeException error) {
            return null;
        }
    }
}
