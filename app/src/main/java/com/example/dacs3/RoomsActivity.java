package com.example.dacs3;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.dacs3.databinding.ActivityRoomsBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class RoomsActivity extends AppCompatActivity {
    private ActivityRoomsBinding binding;
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final List<House> allRooms = new ArrayList<>();
    private boolean savedOnly;
    private final Runnable refreshFavorites = () -> { if (binding != null) renderRooms(); };

    @Override protected void onStart() {
        super.onStart();
        FavoriteRooms.addListener(refreshFavorites);
    }

    @Override protected void onStop() {
        FavoriteRooms.removeListener(refreshFavorites);
        super.onStop();
    }

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRoomsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        EdgeToEdge.apply(this, binding.getRoot());
        binding.rvRooms.setLayoutManager(new LinearLayoutManager(this));
        if (savedInstanceState != null) savedOnly = savedInstanceState.getBoolean("savedOnly");
        binding.btnSavedRooms.setOnClickListener(v -> {
            savedOnly = !savedOnly;
            renderRooms();
        });
        binding.btnCreateListing.setOnClickListener(v -> openRoomForm());
        binding.btnMyListings.setOnClickListener(v -> {
            if (FirebaseAuth.getInstance().getCurrentUser() == null) {
                Toast.makeText(this, "Đăng nhập để quản lý tin.", Toast.LENGTH_SHORT).show();
                startActivity(new Intent(this, LoginActivity.class));
            } else startActivity(new Intent(this, MyRoomsActivity.class));
        });
        binding.bottomNavRooms.setSelectedItemId(R.id.nav_rooms);
        binding.bottomNavRooms.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_rooms) return true;
            if (id == R.id.nav_chat) {
                startActivity(new Intent(this, ChatActivity.class)); finish(); return true;
            }
            if (id == R.id.nav_home) {
                startActivity(new Intent(this, MainActivity.class)); finish(); return true;
            }
            if (id == R.id.nav_blog) {
                startActivity(new Intent(this, BlogActivity.class)); finish(); return true;
            }
            if (id == R.id.nav_profile) {
                startActivity(new Intent(this, ProfileActivity.class)); finish(); return true;
            }
            return false;
        });
    }

    @Override protected void onResume() {
        super.onResume();
        if (binding != null) loadRooms();
    }

    @Override protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean("savedOnly", savedOnly);
    }

    private void openRoomForm() {
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            Toast.makeText(this, "Đăng nhập để đăng tin phòng.", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, LoginActivity.class));
            return;
        }
        startActivity(new Intent(this, RoomFormActivity.class));
    }

    private void loadRooms() {
        binding.tvRoomsStatus.setText("Đang tải tin phòng…");
        binding.tvRoomsStatus.setVisibility(View.VISIBLE);
        db.collection("Rooms").whereEqualTo("active", true).get().addOnSuccessListener(snapshot -> {
            List<House> rooms = new ArrayList<>();
            NumberFormat format = NumberFormat.getNumberInstance(new Locale("vi", "VN"));
            for (QueryDocumentSnapshot document : snapshot) {
                Number price = document.get("monthlyPrice", Number.class);
                if (price == null) continue;
                House room = House.fromDocument(document, format.format(price.longValue()) + " VNĐ/tháng");
                if (room != null) rooms.add(room);
            }
            allRooms.clear();
            allRooms.addAll(rooms);
            renderRooms();
        }).addOnFailureListener(error -> binding.tvRoomsStatus.setText(
                "Không tải được tin. Hãy kiểm tra kết nối và Firestore Rules."));
    }

    private void renderRooms() {
        List<House> visible = new ArrayList<>();
        for (House room : allRooms) {
            if (!savedOnly || FavoriteRooms.contains(this, room.getId())) visible.add(room);
        }
        binding.btnSavedRooms.setText(savedOnly ? "Xem tất cả phòng" : "♡ Phòng đã lưu");
        binding.rvRooms.setAdapter(new HouseAdapter(visible, room -> RoomDialogs.showDetails(this, room)));
        if (savedOnly && visible.isEmpty()) binding.tvRoomsStatus.setText("Chưa có phòng đã lưu đang cho thuê.");
        else if (visible.isEmpty()) binding.tvRoomsStatus.setText("Chưa có phòng đang cho thuê.");
        else binding.tvRoomsStatus.setText(visible.size() + (savedOnly ? " phòng đã lưu" : " phòng đang cho thuê"));
    }
}
