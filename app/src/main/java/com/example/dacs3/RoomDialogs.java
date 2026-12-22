package com.example.dacs3;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.ViewGroup;
import android.widget.ImageView;

public final class RoomDialogs {
    private RoomDialogs() { }

    public static void showDetails(Context context, House room) {
        String message = room.getAddress() + "\n\n" + room.getPrice() +
                "\nĐiện thoại: " + room.getContactPhone();
        AlertDialog.Builder builder = new AlertDialog.Builder(context)
                .setTitle(room.getTitle())
                .setMessage(message)
                .setPositiveButton("Gọi chủ tin", (dialog, which) -> {
                    Intent intent = new Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", room.getContactPhone(), null));
                    context.startActivity(intent);
                })
                .setNegativeButton("Đóng", null);
        if (RoomPhotos.hasPhoto(room)) {
            ImageView photo = new ImageView(context);
            int height = Math.round(200 * context.getResources().getDisplayMetrics().density);
            photo.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, height));
            photo.setScaleType(ImageView.ScaleType.CENTER_CROP);
            photo.setContentDescription("Ảnh phòng " + room.getTitle());
            RoomPhotos.bind(photo, room);
            builder.setView(photo);
        }
        builder.show();
    }
}
