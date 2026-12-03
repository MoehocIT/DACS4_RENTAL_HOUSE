package com.example.dacs3;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.dacs3.databinding.ActivityBlogBinding;
import java.util.Arrays;
import java.util.List;

public class BlogActivity extends AppCompatActivity {
    private ActivityBlogBinding binding;
    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityBlogBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        EdgeToEdge.apply(this, binding.getRoot());
        List<Blog> blogs = Arrays.asList(
                new Blog("1", "Cách chọn phòng trọ an toàn", "Bạn nên kiểm tra hệ thống điện nước...", "Admin", "10/05/2026"),
                new Blog("2", "Nội quy phòng trọ mới nhất", "Giờ giấc ra vào và quy định rác thải...", "Chủ trọ", "12/05/2026"),
                new Blog("3", "Mẹo trang trí phòng trọ nhỏ", "Sử dụng gương và đèn led để tạo không gian...", "Nhi Trần", "15/05/2026")
        );
        binding.rvBlogList.setLayoutManager(new LinearLayoutManager(this));
        binding.rvBlogList.setAdapter(new BlogAdapter(blogs));
    }
}
