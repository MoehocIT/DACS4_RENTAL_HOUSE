package com.example.dacs3;

import android.content.ContentResolver;
import android.graphics.Bitmap;
import android.graphics.ImageDecoder;
import android.net.Uri;
import android.util.Base64;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

/** Produces the same bounded JPEG data format used by the website. */
public final class RoomPhotoEncoder {
    private RoomPhotoEncoder() { }

    public static String encode(ContentResolver resolver, Uri uri) throws IOException {
        ImageDecoder.Source source = ImageDecoder.createSource(resolver, uri);
        Bitmap bitmap = ImageDecoder.decodeBitmap(source, (decoder, info, ignored) -> {
            int width = info.getSize().getWidth();
            int height = info.getSize().getHeight();
            float scale = Math.min(1f, 1200f / Math.max(width, height));
            decoder.setTargetSize(Math.max(1, Math.round(width * scale)), Math.max(1, Math.round(height * scale)));
            decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
        });
        try {
            String prefix = "data:image/jpeg;base64,";
            Bitmap current = bitmap;
            try {
                for (int attempt = 0; attempt < 3; attempt++) {
                    for (int quality : new int[]{80, 65, 50, 35, 20}) {
                        ByteArrayOutputStream output = new ByteArrayOutputStream();
                        if (!current.compress(Bitmap.CompressFormat.JPEG, quality, output)) throw new IOException("Không nén được ảnh.");
                        String encoded = prefix + Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP);
                        if (encoded.length() <= 200000) return encoded;
                    }
                    Bitmap smaller = Bitmap.createScaledBitmap(current, Math.max(1, current.getWidth() * 2 / 3),
                            Math.max(1, current.getHeight() * 2 / 3), true);
                    if (current != bitmap && current != smaller) current.recycle();
                    current = smaller;
                }
            } finally {
                if (current != bitmap) current.recycle();
            }
            throw new IOException("Ảnh quá lớn. Hãy chọn ảnh nhỏ hơn.");
        } finally {
            bitmap.recycle();
        }
    }
}
