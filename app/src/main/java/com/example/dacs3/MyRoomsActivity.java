package com.example.dacs3;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.dacs3.databinding.ActivityMyRoomsBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MyRoomsActivity extends AppCompatActivity {
    private ActivityMyRoomsBinding binding;
    private final Map<String, Boolean> activeById = new HashMap<>();
    private int loadVersion;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMyRoomsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        EdgeToEdge.apply(this, binding.getRoot());
        binding.rvMyRooms.setLayoutManager(new LinearLayoutManager(this));
        binding.btnBackMyRooms.setOnClickListener(v -> finish());
    }

    @Override protected void onResume() {
        super.onResume();
        loadRooms();
    }

    private void loadRooms() {
        if (FirebaseAuth.getInstance().getCurrentUser() == null) { finish(); return; }
        int version = ++loadVersion;
        String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();
        binding.tvMyRoomsStatus.setText("Đang tải tin…");
        FirebaseFirestore.getInstance().collection("Rooms").whereEqualTo("ownerId", uid).get()
                .addOnSuccessListener(snapshot -> {
                    if (version != loadVersion || isFinishing() || isDestroyed()) return;
                    List<House> rooms = new ArrayList<>();
                    activeById.clear();
                    NumberFormat format = NumberFormat.getNumberInstance(new Locale("vi", "VN"));
                    for (QueryDocumentSnapshot document : snapshot) {
                        Number price = document.get("monthlyPrice", Number.class);
                        if (price == null) continue;
                        House room = House.fromDocument(document, format.format(price.longValue()) + " VNĐ/tháng");
                        if (room == null) continue;
                        rooms.add(room);
                        activeById.put(room.getId(), Boolean.TRUE.equals(document.getBoolean("active")));
                    }
                    binding.rvMyRooms.setAdapter(new HouseAdapter(rooms, this::showActions, false, null));
                    binding.tvMyRoomsStatus.setText(rooms.isEmpty() ? "Bạn chưa có tin phòng nào."
                            : rooms.size() + " tin. Chạm vào tin để quản lý.");
                }).addOnFailureListener(error -> {
                    if (version == loadVersion && !isFinishing()) {
                        binding.tvMyRoomsStatus.setText("Không tải được tin. Kiểm tra kết nối rồi mở lại.");
                    }
                });
    }

    private void showActions(House room) {
        boolean active = Boolean.TRUE.equals(activeById.get(room.getId()));
        String[] actions = {"Sửa tin", active ? "Ẩn tin" : "Hiện tin", "Xóa tin"};
        new AlertDialog.Builder(this)
                .setTitle(room.getTitle())
                .setMessage(active ? "Trạng thái: Đang hiển thị" : "Trạng thái: Đã ẩn")
                .setItems(actions, (dialog, which) -> {
                    if (which == 0) {
                        startActivity(new Intent(this, RoomFormActivity.class)
                                .putExtra(RoomFormActivity.EXTRA_ROOM_ID, room.getId()));
                    } else if (which == 1) {
                        changeRoom(room.getId(), !active, false);
                    } else {
                        new AlertDialog.Builder(this).setTitle("Xóa tin phòng?")
                                .setMessage("Tin sẽ bị xóa vĩnh viễn.")
                                .setNegativeButton("Hủy", null)
                                .setPositiveButton("Xóa", (d, w) -> changeRoom(room.getId(), false, true)).show();
                    }
                }).setNegativeButton("Đóng", null).show();
    }

    private void changeRoom(String id, boolean active, boolean delete) {
        DocumentReference reference = FirebaseFirestore.getInstance().collection("Rooms").document(id);
        com.google.android.gms.tasks.Task<Void> task = delete ? reference.delete() : reference.update("active", active);
        task.addOnSuccessListener(unused -> {
            if (isFinishing() || isDestroyed()) return;
            Toast.makeText(this, delete ? "Đã xóa tin." : "Đã cập nhật trạng thái.", Toast.LENGTH_SHORT).show();
            loadRooms();
        }).addOnFailureListener(error -> {
            if (!isFinishing()) Toast.makeText(this, "Không thực hiện được. Kiểm tra kết nối và quyền.", Toast.LENGTH_LONG).show();
        });
    }
}
