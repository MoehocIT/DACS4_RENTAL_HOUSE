package com.example.dacs3;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.dacs3.databinding.ActivityProfileBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

public class ProfileActivity extends AppCompatActivity {
    private static final int PICK_IMAGE_REQUEST = 100;
    private ActivityProfileBinding binding;
    private final FirebaseAuth auth = FirebaseAuth.getInstance();
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityProfileBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        EdgeToEdge.apply(this, binding.getRoot());
        loadUserData(); setupBottomNavigation(); setupRoleToggle();
        binding.btnEditAvatar.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_PICK); intent.setType("image/*");
            startActivityForResult(intent, PICK_IMAGE_REQUEST);
        });
        binding.btnLogout.setOnClickListener(v -> {
            auth.signOut();
            Intent intent = new Intent(this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent); finish();
        });
        binding.btnPersonalInfo.setOnClickListener(v -> startActivity(new Intent(this, EditProfileActivity.class)));
    }

    private void loadUserData() {
        if (auth.getCurrentUser() == null) return;
        db.collection("Users").document(auth.getCurrentUser().getUid()).get().addOnSuccessListener(doc -> {
            if (doc.exists()) binding.tvProfileName.setText(doc.getString("fullName") == null ? "Nhi" : doc.getString("fullName"));
        });
    }

    private void setupBottomNavigation() {
        binding.bottomNavProfile.setSelectedItemId(R.id.nav_profile);
        binding.bottomNavProfile.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_home) {
                startActivity(new Intent(this, MainActivity.class)); overridePendingTransition(0, 0); finish(); return true;
            } else if (id == R.id.nav_rooms) {
                startActivity(new Intent(this, RoomsActivity.class)); overridePendingTransition(0, 0); finish(); return true;
            } else if (id == R.id.nav_chat) {
                startActivity(new Intent(this, ChatActivity.class)); overridePendingTransition(0, 0); finish(); return true;
            } else if (id == R.id.nav_blog) {
                startActivity(new Intent(this, BlogActivity.class)); overridePendingTransition(0, 0); finish(); return true;
            } else return id == R.id.nav_profile;
        });
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_IMAGE_REQUEST && resultCode == Activity.RESULT_OK && data != null) {
            Uri imageUri = data.getData();
            if (imageUri != null) {
                binding.ivAvatar.setImageURI(imageUri);
                Toast.makeText(this, "Đã cập nhật ảnh đại diện", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void setupRoleToggle() {
        binding.toggleRoleGroup.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            if (checkedId == R.id.btnSeekerMode) {
                binding.layoutSeekerMenu.setVisibility(View.VISIBLE); binding.layoutHostMenu.setVisibility(View.GONE);
            } else if (checkedId == R.id.btnHostMode) {
                binding.layoutSeekerMenu.setVisibility(View.GONE); binding.layoutHostMenu.setVisibility(View.VISIBLE);
            }
        });
    }
}
