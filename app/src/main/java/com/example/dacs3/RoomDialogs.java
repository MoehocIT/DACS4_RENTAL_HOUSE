package com.example.dacs3;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;

public final class RoomDialogs {
    private RoomDialogs() { }

    public static void showDetails(Context context, House room) {
        String message = room.getAddress() + "\n\n" + room.getPrice() +
                "\nĐiện thoại: " + room.getContactPhone();
        new AlertDialog.Builder(context)
                .setTitle(room.getTitle())
                .setMessage(message)
                .setPositiveButton("Gọi chủ tin", (dialog, which) -> {
                    Intent intent = new Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", room.getContactPhone(), null));
                    context.startActivity(intent);
                })
                .setNegativeButton("Đóng", null)
                .show();
    }
}
