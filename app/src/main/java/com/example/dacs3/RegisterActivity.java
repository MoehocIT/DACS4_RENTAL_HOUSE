package com.example.dacs3;

import android.os.Bundle;
import android.util.Patterns;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.dacs3.databinding.ActivityRegisterBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.HashMap;
import java.util.Map;

public class RegisterActivity extends AppCompatActivity {
    private ActivityRegisterBinding binding;
    private FirebaseAuth auth;
    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRegisterBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        EdgeToEdge.apply(this, binding.getRoot());
        auth = FirebaseAuth.getInstance();
        binding.btnRegisterSubmit.setOnClickListener(v -> performRegistration());
        binding.tvBackToLogin.setOnClickListener(v -> finish());
    }

    private void performRegistration() {
        String name = binding.etFullName.getText().toString().trim();
        String email = binding.etEmail.getText().toString().trim();
        String phone = binding.etPhone.getText().toString().trim();
        String password = binding.etPassReg.getText().toString().trim();
        String confirm = binding.etConfirmPass.getText().toString().trim();
        if (name.isEmpty() || email.isEmpty() || phone.isEmpty() || password.isEmpty() || confirm.isEmpty()) {
            Toast.makeText(this, "Vui lòng nhập đầy đủ thông tin", Toast.LENGTH_SHORT).show(); return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.etEmail.setError("Email không đúng định dạng"); return;
        }
        if (!password.equals(confirm)) { binding.etConfirmPass.setError("Mật khẩu xác nhận không khớp"); return; }
        if (password.length() < 6) { binding.etPassReg.setError("Mật khẩu phải từ 6 ký tự trở lên"); return; }
        Toast.makeText(this, "Đang xử lý đăng ký...", Toast.LENGTH_SHORT).show();
        auth.createUserWithEmailAndPassword(email, password).addOnCompleteListener(this, task -> {
            if (!task.isSuccessful()) {
                String message = task.getException() == null ? "Không thể đăng ký" : task.getException().getMessage();
                Toast.makeText(this, "Lỗi: " + message, Toast.LENGTH_SHORT).show(); return;
            }
            if (auth.getCurrentUser() == null) return;
            String userId = auth.getCurrentUser().getUid();
            Map<String, Object> user = new HashMap<>();
            user.put("fullName", name); user.put("email", email); user.put("phone", phone); user.put("role", "User");
            FirebaseFirestore.getInstance().collection("Users").document(userId).set(user)
                    .addOnSuccessListener(unused -> {
                        Toast.makeText(this, "Đăng ký và lưu dữ liệu thành công!", Toast.LENGTH_SHORT).show(); finish();
                    }).addOnFailureListener(e -> Toast.makeText(this, "Lỗi lưu dữ liệu: " + e.getMessage(), Toast.LENGTH_SHORT).show());
        });
    }
}
