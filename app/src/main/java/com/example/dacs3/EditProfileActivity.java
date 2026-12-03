package com.example.dacs3;

import android.os.Bundle;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.dacs3.databinding.ActivityEditProfileBinding;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import java.util.HashMap;
import java.util.Map;

public class EditProfileActivity extends AppCompatActivity {
    private ActivityEditProfileBinding binding;
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final FirebaseAuth auth = FirebaseAuth.getInstance();

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityEditProfileBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        EdgeToEdge.apply(this, binding.getRoot());
        FirebaseUser currentUser = auth.getCurrentUser();
        if (currentUser == null) { finish(); return; }
        String uid = currentUser.getUid();
        db.collection("Users").document(uid).get().addOnSuccessListener(doc -> {
            if (doc.exists()) {
                binding.etEditName.setText(doc.getString("fullName"));
                binding.etEditPhone.setText(doc.getString("phone"));
                binding.etEditEmail.setText(doc.getString("email"));
            }
        });
        binding.btnSaveProfile.setOnClickListener(v -> saveProfile());
    }

    private void saveProfile() {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) { finish(); return; }
        String name = binding.etEditName.getText().toString().trim();
        String phone = binding.etEditPhone.getText().toString().trim();
        String newEmail = binding.etEditEmail.getText().toString().trim();
        String oldPassword = binding.etOldPassword.getText().toString().trim();
        if (name.isEmpty() || phone.isEmpty() || newEmail.isEmpty()) {
            Toast.makeText(this, "Vui lòng không để trống", Toast.LENGTH_SHORT).show(); return;
        }
        String oldEmail = user.getEmail();
        if (oldEmail != null && !newEmail.equals(oldEmail)) {
            if (oldPassword.isEmpty()) {
                Toast.makeText(this, "Vui lòng nhập mật khẩu cũ để xác nhận đổi Email", Toast.LENGTH_SHORT).show(); return;
            }
            user.reauthenticate(EmailAuthProvider.getCredential(oldEmail, oldPassword)).addOnCompleteListener(task -> {
                if (!task.isSuccessful()) {
                    Toast.makeText(this, "Mật khẩu hiện tại không chính xác", Toast.LENGTH_SHORT).show(); return;
                }
                user.updateEmail(newEmail).addOnCompleteListener(emailTask -> {
                    if (emailTask.isSuccessful()) saveToFirestore(user.getUid(), name, phone, newEmail);
                    else Toast.makeText(this, "Lỗi: " + (emailTask.getException() == null ? "Không đổi được email" : emailTask.getException().getMessage()), Toast.LENGTH_LONG).show();
                });
            });
        } else {
            saveToFirestore(user.getUid(), name, phone, oldEmail == null ? newEmail : oldEmail);
        }
    }

    private void saveToFirestore(String uid, String name, String phone, String email) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("fullName", name); updates.put("phone", phone); updates.put("email", email);
        db.collection("Users").document(uid).set(updates, SetOptions.merge())
                .addOnSuccessListener(unused -> {
                    Toast.makeText(this, "Đã cập nhật thông tin tài khoản", Toast.LENGTH_SHORT).show(); finish();
                }).addOnFailureListener(e -> Toast.makeText(this, "Lỗi Firestore: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }
}
