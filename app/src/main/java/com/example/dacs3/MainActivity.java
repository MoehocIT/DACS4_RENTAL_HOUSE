package com.example.dacs3;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.View;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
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
    private final Runnable refreshFavorites = () -> {
        if (this.binding != null && this.binding.rvHouses.getAdapter() != null)
            this.binding.rvHouses.getAdapter().notifyDataSetChanged();
    };

    @Override protected void onStart() {
        super.onStart();
        FavoriteRooms.addListener(refreshFavorites);
        refreshFavorites.run();
    }

    @Override protected void onStop() {
        FavoriteRooms.removeListener(refreshFavorites);
        super.onStop();
    }
    private ActivityMainBinding binding;
    private FirebaseAuth auth;
    private FirebaseFirestore db;
    private List<House> houses;
    private ActivityResultLauncher<String[]> locationPermissionRequest;
    private Location lastLocation;
    private boolean automaticLocationAttempted;
    private boolean locationInProgress;
    private static final long LOCATION_REFRESH_MS = 120_000L;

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
            else {
                binding.tvLocationStatus.setText("Chưa có quyền vị trí. Bạn có thể bật quyền để nhận gợi ý gần bạn.");
                binding.btnFindNearby.setEnabled(true);
            }
        });
        setupBanner(); setupHouseRecyclerView();
        binding.btnFindNearby.setOnClickListener(v -> requestNearbyLocation());
        binding.switchNearbyRadius.setOnCheckedChangeListener((button, checked) -> {
            if (lastLocation == null) {
                if (checked) {
                    button.setChecked(false);
                    Toast.makeText(this, "Hãy lấy vị trí trước khi lọc theo bán kính.", Toast.LENGTH_SHORT).show();
                    requestNearbyLocation();
                }
                return;
            }
            showNearbyHouses(lastLocation);
        });
        fetchUserRoleAndSetupFeatures(); setupNavigationAndClicks();
    }

    @Override protected void onResume() {
        super.onResume();
        if (!hasLocationPermission() || (lastLocation != null &&
                SystemClock.elapsedRealtime() - lastLocation.getElapsedRealtimeNanos() / 1_000_000L > LOCATION_REFRESH_MS)) {
            lastLocation = null;
            binding.switchNearbyRadius.setChecked(false);
        }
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
                    binding.btnFindNearby.setEnabled(true);
                    if (loaded.isEmpty()) {
                        showHouses(houses);
                        binding.tvLocationStatus.setText("Chưa có tin phòng đang cho thuê. Hãy đăng tin đầu tiên.");
                    } else if (lastLocation != null) {
                        showNearbyHouses(lastLocation);
                    } else {
                        showHouses(houses);
                        binding.tvLocationStatus.setText("Đã tải " + loaded.size() + " phòng. Đang chuẩn bị gợi ý theo vị trí.");
                        startAutomaticLocation();
                    }
                })
                .addOnFailureListener(error -> {
                    binding.btnFindNearby.setEnabled(true);
                    binding.tvLocationStatus.setText("Không tải được tin phòng. Kiểm tra kết nối hoặc quyền Firebase.");
                });
    }

    private void showHouses(List<House> rooms) {
        binding.rvHouses.setAdapter(new HouseAdapter(rooms, house -> RoomDialogs.showDetails(this, house)));
    }

    private void startAutomaticLocation() {
        if (hasLocationPermission()) {
            findNearbyHouses();
            return;
        }
        if (!automaticLocationAttempted && !getPreferences(MODE_PRIVATE).getBoolean("locationAsked", false)) {
            automaticLocationAttempted = true;
            requestNearbyLocation();
            return;
        }
        binding.tvLocationStatus.setText("Bấm tìm phòng gần tôi để cấp quyền vị trí và xem gợi ý.");
    }

    private boolean hasLocationPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    private void requestNearbyLocation() {
        boolean fine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        boolean coarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        if (!fine && !coarse) {
            if (getPreferences(MODE_PRIVATE).getBoolean("locationAsked", false)
                    && !shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_COARSE_LOCATION)
                    && !shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION)) {
                new AlertDialog.Builder(this)
                        .setTitle("Bật quyền vị trí")
                        .setMessage("Mở cài đặt ứng dụng và cấp quyền vị trí để tìm phòng gần bạn.")
                        .setNegativeButton("Để sau", null)
                        .setPositiveButton("Mở cài đặt", (dialog, which) -> startActivity(new Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))))
                        .show();
                return;
            }
            getPreferences(MODE_PRIVATE).edit().putBoolean("locationAsked", true).apply();
            locationPermissionRequest.launch(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION});
        } else findNearbyHouses();
    }

    @SuppressWarnings("MissingPermission")
    private void findNearbyHouses() {
        if (locationInProgress || houses.isEmpty()) return;
        LocationManager manager = (LocationManager) getSystemService(LOCATION_SERVICE);
        String provider = manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) ? LocationManager.NETWORK_PROVIDER
                : manager.isProviderEnabled(LocationManager.GPS_PROVIDER) ? LocationManager.GPS_PROVIDER : null;
        if (provider == null) {
            binding.tvLocationStatus.setText("Hãy bật dịch vụ vị trí rồi bấm tìm phòng gần tôi."); return;
        }
        locationInProgress = true;
        binding.btnFindNearby.setEnabled(false); binding.tvLocationStatus.setText("Đang xác định vị trí của bạn…");
        try {
            manager.getCurrentLocation(provider, null, getMainExecutor(), location -> {
            locationInProgress = false;
            if (isFinishing() || isDestroyed()) return;
            binding.btnFindNearby.setEnabled(true);
            if (location == null) {
                binding.tvLocationStatus.setText("Chưa lấy được vị trí. Hãy bật GPS và thử lại.");
                Toast.makeText(this, "Không lấy được vị trí hiện tại.", Toast.LENGTH_SHORT).show(); return;
            }
            lastLocation = location;
            showNearbyHouses(location);
            });
        } catch (SecurityException | IllegalArgumentException error) {
            locationInProgress = false;
            binding.btnFindNearby.setEnabled(true);
            binding.tvLocationStatus.setText("Chưa truy cập được vị trí. Kiểm tra quyền và dịch vụ vị trí.");
        }
    }

    private void showNearbyHouses(Location location) {
            List<House> nearby = new ArrayList<>();
            for (House house : houses) {
                float[] result = new float[1];
                Location.distanceBetween(location.getLatitude(), location.getLongitude(), house.getLatitude(), house.getLongitude(), result);
                if (binding.switchNearbyRadius.isChecked() && result[0] > 3000f) continue;
                nearby.add(house.withDistanceMeters(result[0]));
            }
            Collections.sort(nearby, (a, b) -> Float.compare(a.getDistanceMeters(), b.getDistanceMeters()));
            showHouses(nearby);
            binding.tvLocationStatus.setText(binding.switchNearbyRadius.isChecked()
                    ? (nearby.isEmpty() ? "Chưa có phòng trong bán kính 3 km. Tắt bộ lọc để xem thêm."
                    : "Có " + nearby.size() + " phòng trong bán kính 3 km.")
                    : "Gợi ý " + nearby.size() + " phòng, gần bạn nhất ở đầu danh sách.");
    }

    private void renderRecyclerView(List<Feature> features) {
        binding.rvFeatures.setLayoutManager(new GridLayoutManager(this, 2));
        binding.rvFeatures.setAdapter(new FeatureAdapter(features, feature ->
                Toast.makeText(this, "Bạn chọn: " + feature.getTitle(), Toast.LENGTH_SHORT).show()));
    }

    private void setupBanner() {
        List<Integer> images = Arrays.asList(R.drawable.rental_banner_living,
                R.drawable.rental_banner_bedroom, R.drawable.rental_banner_apartment);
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
