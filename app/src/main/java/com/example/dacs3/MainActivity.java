package com.example.dacs3;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.dacs3.databinding.ActivityMainBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {
    private ActivityMainBinding binding;
    private FirebaseAuth auth;
    private FirebaseFirestore db;
    private List<House> houses;
    private ActivityResultLauncher<String[]> locationPermissionRequest;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        EdgeToEdge.apply(this, binding.getRoot());
        auth = FirebaseAuth.getInstance(); db = FirebaseFirestore.getInstance();
        locationPermissionRequest = registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), permissions -> {
            Boolean fine = permissions.get(Manifest.permission.ACCESS_FINE_LOCATION);
            Boolean coarse = permissions.get(Manifest.permission.ACCESS_COARSE_LOCATION);
            if (Boolean.TRUE.equals(fine) || Boolean.TRUE.equals(coarse)) findNearbyHouses();
            else Toast.makeText(this, "Cần quyền vị trí để tìm phòng gần bạn.", Toast.LENGTH_LONG).show();
        });
        setupBanner(); setupHouseRecyclerView();
        binding.btnFindNearby.setOnClickListener(v -> requestNearbyLocation());
        fetchUserRoleAndSetupFeatures(); setupNavigationAndClicks();
    }

    @Override protected void onResume() {
        super.onResume();
        fetchUserRoleAndSetupFeatures();
        loadActiveRooms();
        binding.bottomNav.setSelectedItemId(R.id.nav_home);
    }

    private void setupNavigationAndClicks() {
        binding.bottomNav.setSelectedItemId(R.id.nav_home);
        binding.bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_home) return true;
            if (id == R.id.nav_rooms) {
                startActivity(new Intent(this, RoomsActivity.class)); overridePendingTransition(0, 0); return true;
            }
            if (id == R.id.nav_chat) {
                startActivity(new Intent(this, ChatActivity.class)); overridePendingTransition(0, 0); return true;
            }
            if (id == R.id.nav_blog) {
                startActivity(new Intent(this, BlogActivity.class)); overridePendingTransition(0, 0); return true;
            }
            if (id == R.id.nav_profile) {
                startActivity(new Intent(this, ProfileActivity.class)); overridePendingTransition(0, 0); return true;
            }
            return false;
        });
        binding.tvTopRegister.setOnClickListener(v -> startActivity(new Intent(this, RegisterActivity.class)));
        binding.tvTopLogin.setOnClickListener(v -> startActivity(new Intent(this, LoginActivity.class)));
    }

    private void fetchUserRoleAndSetupFeatures() {
        List<Feature> features = Arrays.asList(
                new Feature(1, "Hóa Đơn", android.R.drawable.ic_dialog_map),
                new Feature(2, "Quản Lý Tài Sản", android.R.drawable.ic_menu_myplaces),
                new Feature(3, "Thống Kê", android.R.drawable.ic_menu_sort_by_size),
                new Feature(4, "Sự Cố Và Sửa Chữa", android.R.drawable.ic_menu_agenda),
                new Feature(5, "Bàn Giao Tài Sản Số", android.R.drawable.ic_dialog_alert),
                new Feature(6, "Ví Hợp Đồng", android.R.drawable.ic_menu_preferences));
        if (auth.getCurrentUser() != null) {
            binding.tvTopLogin.setVisibility(View.GONE); binding.tvTopRegister.setVisibility(View.GONE);
            binding.tvUserNameTop.setVisibility(View.VISIBLE);
            db.collection("Users").document(auth.getCurrentUser().getUid()).get().addOnSuccessListener(document -> {
                if (document.exists()) {
                    String name = document.getString("fullName");
                    binding.tvUserNameTop.setText(" " + (name == null ? "Người dùng" : name));
                }
                renderRecyclerView(features);
            }).addOnFailureListener(e -> renderRecyclerView(features));
        } else {
            binding.tvTopLogin.setVisibility(View.VISIBLE); binding.tvTopRegister.setVisibility(View.VISIBLE);
            binding.tvUserNameTop.setVisibility(View.GONE); renderRecyclerView(features);
        }
    }

    private void setupHouseRecyclerView() {
        houses = new ArrayList<>();
        binding.rvHouses.setLayoutManager(new LinearLayoutManager(this));
        showHouses(houses);
        binding.tvLocationStatus.setText("Đang tải tin phòng từ Firebase…");
        binding.btnFindNearby.setEnabled(false);
    }

    private void loadActiveRooms() {
        if (houses == null) houses = new ArrayList<>();
        db.collection("Rooms").whereEqualTo("active", true).get()
                .addOnSuccessListener(snapshot -> {
                    List<House> loaded = new ArrayList<>();
                    NumberFormat priceFormat = NumberFormat.getNumberInstance(new Locale("vi", "VN"));
                    for (QueryDocumentSnapshot document : snapshot) {
                        Number amount = document.get("monthlyPrice", Number.class);
                        if (amount == null) continue;
                        House room = House.fromDocument(document,
                                priceFormat.format(amount.longValue()) + " VNĐ/tháng");
                        if (room != null) loaded.add(room);
                    }
                    houses = loaded;
                    showHouses(houses);
                    binding.btnFindNearby.setEnabled(true);
                    binding.tvLocationStatus.setText(loaded.isEmpty()
                            ? "Chưa có tin phòng đang cho thuê. Hãy đăng tin đầu tiên."
                            : "Đã tải " + loaded.size() + " phòng. Bật vị trí để tìm phòng gần bạn.");
                })
                .addOnFailureListener(error -> {
                    binding.btnFindNearby.setEnabled(true);
                    binding.tvLocationStatus.setText("Không tải được tin phòng. Kiểm tra kết nối hoặc quyền Firebase.");
                });
    }

    private void showHouses(List<House> rooms) {
        binding.rvHouses.setAdapter(new HouseAdapter(rooms, house -> RoomDialogs.showDetails(this, house)));
    }

    private void requestNearbyLocation() {
        boolean fine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        boolean coarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        if (!fine && !coarse) {
            locationPermissionRequest.launch(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION});
        } else findNearbyHouses();
    }

    @SuppressWarnings("MissingPermission")
    private void findNearbyHouses() {
        LocationManager manager = (LocationManager) getSystemService(LOCATION_SERVICE);
        String provider = manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) ? LocationManager.NETWORK_PROVIDER
                : manager.isProviderEnabled(LocationManager.GPS_PROVIDER) ? LocationManager.GPS_PROVIDER : null;
        if (provider == null) {
            Toast.makeText(this, "Hãy bật GPS hoặc dịch vụ vị trí rồi thử lại.", Toast.LENGTH_LONG).show(); return;
        }
        if (houses.isEmpty()) {
            Toast.makeText(this, "Hiện chưa có tin phòng để tìm.", Toast.LENGTH_SHORT).show(); return;
        }
        binding.btnFindNearby.setEnabled(false); binding.tvLocationStatus.setText("Đang xác định vị trí của bạn…");
        manager.getCurrentLocation(provider, null, getMainExecutor(), location -> {
            binding.btnFindNearby.setEnabled(true);
            if (location == null) {
                binding.tvLocationStatus.setText("Chưa lấy được vị trí. Hãy bật GPS và thử lại.");
                Toast.makeText(this, "Không lấy được vị trí hiện tại.", Toast.LENGTH_SHORT).show(); return;
            }
            List<House> nearby = new ArrayList<>();
            for (House house : houses) {
                float[] result = new float[1];
                Location.distanceBetween(location.getLatitude(), location.getLongitude(), house.getLatitude(), house.getLongitude(), result);
                nearby.add(house.withDistanceMeters(result[0]));
            }
            Collections.sort(nearby, (a, b) -> Float.compare(a.getDistanceMeters(), b.getDistanceMeters()));
            showHouses(nearby);
            binding.tvLocationStatus.setText("Đã sắp xếp " + nearby.size() + " phòng theo khoảng cách gần nhất.");
        });
    }

    private void renderRecyclerView(List<Feature> features) {
        binding.rvFeatures.setLayoutManager(new GridLayoutManager(this, 2));
        binding.rvFeatures.setAdapter(new FeatureAdapter(features, feature ->
                Toast.makeText(this, "Bạn chọn: " + feature.getTitle(), Toast.LENGTH_SHORT).show()));
    }

    private void setupBanner() {
        List<Integer> images = Arrays.asList(R.drawable.background, R.drawable.background1, R.drawable.background2, R.drawable.background3);
        binding.viewPagerBanner.setAdapter(new BannerAdapter(images));
        Handler handler = new Handler(Looper.getMainLooper());
        Runnable[] advance = new Runnable[1];
        advance[0] = () -> {
            int current = binding.viewPagerBanner.getCurrentItem();
            binding.viewPagerBanner.setCurrentItem(current == images.size() - 1 ? 0 : current + 1, true);
            handler.postDelayed(advance[0], 3000);
        };
        handler.postDelayed(advance[0], 3000);
    }
}
