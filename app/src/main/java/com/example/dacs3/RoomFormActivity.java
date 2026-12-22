package com.example.dacs3;

import android.Manifest;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.os.Bundle;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import com.example.dacs3.databinding.ActivityRoomFormBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class RoomFormActivity extends AppCompatActivity {
    private ActivityRoomFormBinding binding;
    private ActivityResultLauncher<String[]> locationPermissionRequest;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRoomFormBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        EdgeToEdge.apply(this, binding.getRoot());
        locationPermissionRequest = registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
            if (Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_FINE_LOCATION)) ||
                    Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_COARSE_LOCATION))) {
                getCurrentLocation();
            } else Toast.makeText(this, "Cho phép vị trí để điền tọa độ phòng.", Toast.LENGTH_SHORT).show();
        });
        binding.btnUseCurrentLocation.setOnClickListener(v -> requestLocation());
        binding.btnSubmitRoom.setOnClickListener(v -> submitRoom());
        binding.btnCancelRoom.setOnClickListener(v -> finish());
    }

    private void requestLocation() {
        boolean fine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        boolean coarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        if (fine || coarse) getCurrentLocation();
        else locationPermissionRequest.launch(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION});
    }

    @SuppressWarnings("MissingPermission")
    private void getCurrentLocation() {
        LocationManager manager = (LocationManager) getSystemService(LOCATION_SERVICE);
        String provider = manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) ? LocationManager.NETWORK_PROVIDER
                : manager.isProviderEnabled(LocationManager.GPS_PROVIDER) ? LocationManager.GPS_PROVIDER : null;
        if (provider == null) {
            Toast.makeText(this, "Hãy bật dịch vụ vị trí rồi thử lại.", Toast.LENGTH_LONG).show(); return;
        }
        binding.btnUseCurrentLocation.setEnabled(false);
        manager.getCurrentLocation(provider, null, getMainExecutor(), location -> {
            binding.btnUseCurrentLocation.setEnabled(true);
            if (location == null) {
                Toast.makeText(this, "Không lấy được vị trí hiện tại.", Toast.LENGTH_SHORT).show(); return;
            }
            binding.etRoomLatitude.setText(String.format(Locale.US, "%.6f", location.getLatitude()));
            binding.etRoomLongitude.setText(String.format(Locale.US, "%.6f", location.getLongitude()));
        });
    }

    private void submitRoom() {
        if (FirebaseAuth.getInstance().getCurrentUser() == null) { finish(); return; }
        String title = binding.etRoomTitle.getText().toString().trim();
        String address = binding.etRoomAddress.getText().toString().trim();
        String phone = binding.etRoomPhone.getText().toString().trim();
        String priceText = binding.etRoomPrice.getText().toString().trim().replace(" ", "").replace(",", "");
        if (title.length() < 5 || title.length() > 100 || address.length() < 5 || address.length() > 200
                || !phone.matches("[0-9+() -]{8,18}")) {
            Toast.makeText(this, "Nhập tiêu đề, địa chỉ và số điện thoại hợp lệ.", Toast.LENGTH_LONG).show(); return;
        }
        double price, latitude, longitude;
        try {
            price = Double.parseDouble(priceText);
            latitude = Double.parseDouble(binding.etRoomLatitude.getText().toString().trim());
            longitude = Double.parseDouble(binding.etRoomLongitude.getText().toString().trim());
        } catch (NumberFormatException error) {
            Toast.makeText(this, "Giá và tọa độ phải là số. Hãy lấy vị trí hiện tại.", Toast.LENGTH_LONG).show(); return;
        }
        if (!Double.isFinite(price) || !Double.isFinite(latitude) || !Double.isFinite(longitude)
                || price <= 0 || price > 1_000_000_000 || latitude < -90 || latitude > 90 || longitude < -180 || longitude > 180) {
            Toast.makeText(this, "Giá hoặc tọa độ nằm ngoài phạm vi hợp lệ.", Toast.LENGTH_LONG).show(); return;
        }
        Map<String, Object> room = new HashMap<>();
        room.put("title", title); room.put("address", address); room.put("phone", phone);
        room.put("monthlyPrice", price); room.put("latitude", latitude); room.put("longitude", longitude);
        room.put("ownerId", FirebaseAuth.getInstance().getCurrentUser().getUid());
        room.put("active", true); room.put("createdAt", FieldValue.serverTimestamp());
        binding.btnSubmitRoom.setEnabled(false);
        FirebaseFirestore.getInstance().collection("Rooms").add(room)
                .addOnSuccessListener(reference -> {
                    Toast.makeText(this, "Đã đăng tin phòng.", Toast.LENGTH_SHORT).show(); finish();
                })
                .addOnFailureListener(error -> {
                    binding.btnSubmitRoom.setEnabled(true);
                    Toast.makeText(this, "Không đăng được tin. Kiểm tra Firestore Rules.", Toast.LENGTH_LONG).show();
                });
    }
}
