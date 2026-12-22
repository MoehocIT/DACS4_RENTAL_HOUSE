package com.example.dacs3;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.location.Location;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import com.example.dacs3.databinding.ActivityRoomFormBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.DocumentSnapshot;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class RoomFormActivity extends AppCompatActivity {
    public static final String EXTRA_ROOM_ID = "roomId";
    private ActivityRoomFormBinding binding;
    private ActivityResultLauncher<String[]> locationPermissionRequest;
    private ActivityResultLauncher<String> photoPicker;
    private final ExecutorService photoWorker = Executors.newSingleThreadExecutor();
    private String photoData;
    private boolean photoBusy;
    private boolean photoRemoved;
    private boolean formInitialized;
    private String editingRoomId;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRoomFormBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        EdgeToEdge.apply(this, binding.getRoot());
        editingRoomId = getIntent().getStringExtra(EXTRA_ROOM_ID);
        if (savedInstanceState != null) {
            photoRemoved = savedInstanceState.getBoolean("photoRemoved");
            formInitialized = savedInstanceState.getBoolean("formInitialized");
        }
        photoPicker = registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
            if (uri != null) preparePhoto(uri);
        });
        binding.btnChoosePhoto.setOnClickListener(v -> photoPicker.launch("image/*"));
        binding.btnRemovePhoto.setOnClickListener(v -> {
            photoData = null;
            photoRemoved = true;
            showPhoto(null);
        });
        if (savedInstanceState != null) {
            photoData = savedInstanceState.getString("roomPhotoData");
            if (photoData != null) {
                String restored = photoData;
                photoWorker.execute(() -> {
                    Bitmap bitmap = RoomPhotos.decode(restored);
                    runOnUiThread(() -> {
                        if (!isFinishing() && !isDestroyed() && restored.equals(photoData)) showPhoto(bitmap);
                    });
                });
            }
        }
        locationPermissionRequest = registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
            if (Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_FINE_LOCATION)) ||
                    Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_COARSE_LOCATION))) {
                getCurrentLocation();
            } else Toast.makeText(this, "Cho phép vị trí để điền tọa độ phòng.", Toast.LENGTH_SHORT).show();
        });
        binding.btnUseCurrentLocation.setOnClickListener(v -> requestLocation());
        binding.btnSubmitRoom.setOnClickListener(v -> submitRoom());
        binding.btnCancelRoom.setOnClickListener(v -> finish());
        if (editingRoomId != null) {
            binding.tvRoomFormTitle.setText("Sửa tin phòng");
            binding.btnSubmitRoom.setText("Lưu thay đổi");
            binding.btnSubmitRoom.setEnabled(false);
            binding.btnChoosePhoto.setEnabled(false);
            loadForEditing();
        }
    }

    private void loadForEditing() {
        if (editingRoomId.isEmpty() || editingRoomId.contains("/") || FirebaseAuth.getInstance().getCurrentUser() == null) {
            finish(); return;
        }
        String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();
        FirebaseFirestore.getInstance().collection("Rooms").document(editingRoomId).get()
                .addOnSuccessListener(document -> {
                    if (isFinishing() || isDestroyed()) return;
                    if (!document.exists() || !uid.equals(document.getString("ownerId"))) {
                        Toast.makeText(this, "Bạn không có quyền sửa tin này.", Toast.LENGTH_LONG).show();
                        finish(); return;
                    }
                    if (!formInitialized) {
                        binding.etRoomTitle.setText(document.getString("title"));
                        binding.etRoomAddress.setText(document.getString("address"));
                        binding.etRoomPhone.setText(document.getString("phone"));
                        setNumber(binding.etRoomPrice, document.get("monthlyPrice"));
                        setNumber(binding.etRoomLatitude, document.get("latitude"));
                        setNumber(binding.etRoomLongitude, document.get("longitude"));
                        photoData = document.getString("imageData");
                        formInitialized = true;
                        if (photoData != null) {
                            String initial = photoData;
                            photoWorker.execute(() -> {
                                Bitmap bitmap = RoomPhotos.decode(initial);
                                runOnUiThread(() -> {
                                    if (!isFinishing() && !isDestroyed() && initial.equals(photoData)) showPhoto(bitmap);
                                });
                            });
                        }
                    }
                    binding.btnSubmitRoom.setEnabled(true);
                    binding.btnChoosePhoto.setEnabled(true);
                }).addOnFailureListener(error -> {
                    if (!isFinishing()) {
                        Toast.makeText(this, "Không tải được tin để sửa.", Toast.LENGTH_LONG).show();
                        finish();
                    }
                });
    }

    private void setNumber(android.widget.EditText field, Object value) {
        if (value instanceof Number) field.setText(value.toString());
    }

    private void preparePhoto(Uri uri) {
        setPhotoBusy(true);
        photoWorker.execute(() -> {
            try {
                String encoded = RoomPhotoEncoder.encode(getContentResolver(), uri);
                Bitmap bitmap = RoomPhotos.decode(encoded);
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    photoData = encoded;
                    photoRemoved = false;
                    showPhoto(bitmap);
                    setPhotoBusy(false);
                });
            } catch (Exception error) {
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    setPhotoBusy(false);
                    Toast.makeText(this, "Không đọc hoặc nén được ảnh. Hãy chọn ảnh khác.", Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void showPhoto(Bitmap bitmap) {
        boolean visible = bitmap != null;
        binding.ivRoomPhoto.setImageBitmap(bitmap);
        binding.ivRoomPhoto.setVisibility(visible ? View.VISIBLE : View.GONE);
        binding.btnRemovePhoto.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    private void setPhotoBusy(boolean busy) {
        photoBusy = busy;
        binding.btnChoosePhoto.setEnabled(!busy);
        binding.btnRemovePhoto.setEnabled(!busy);
        binding.btnSubmitRoom.setEnabled(!busy);
        binding.btnChoosePhoto.setText(busy ? "Đang xử lý ảnh…" : "Chọn ảnh phòng (tùy chọn)");
    }

    @Override protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (photoData != null) outState.putString("roomPhotoData", photoData);
        outState.putBoolean("photoRemoved", photoRemoved);
        outState.putBoolean("formInitialized", formInitialized);
    }

    @Override protected void onDestroy() {
        photoWorker.shutdownNow();
        super.onDestroy();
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
        if (photoBusy) return;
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
        if (photoData != null) room.put("imageData", photoData);
        binding.btnSubmitRoom.setEnabled(false);
        com.google.android.gms.tasks.Task<?> write;
        if (editingRoomId != null) {
            if (photoRemoved) room.put("imageData", FieldValue.delete());
            write = FirebaseFirestore.getInstance().collection("Rooms").document(editingRoomId).update(room);
        } else {
            room.put("ownerId", FirebaseAuth.getInstance().getCurrentUser().getUid());
            room.put("active", true); room.put("createdAt", FieldValue.serverTimestamp());
            write = FirebaseFirestore.getInstance().collection("Rooms").add(room);
        }
        write.addOnSuccessListener(reference -> {
                    Toast.makeText(this, editingRoomId == null ? "Đã đăng tin phòng." : "Đã lưu thay đổi.", Toast.LENGTH_SHORT).show(); finish();
                })
                .addOnFailureListener(error -> {
                    binding.btnSubmitRoom.setEnabled(true);
                    Toast.makeText(this, "Không lưu được tin. Kiểm tra kết nối và Firestore Rules.", Toast.LENGTH_LONG).show();
                });
    }
}
