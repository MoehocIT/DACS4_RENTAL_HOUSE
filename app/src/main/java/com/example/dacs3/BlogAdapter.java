package com.example.dacs3;

import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.dacs3.databinding.ItemBlogBinding;
import java.util.List;

public class BlogAdapter extends RecyclerView.Adapter<BlogAdapter.BlogViewHolder> {
    private final List<Blog> blogList;
    public BlogAdapter(List<Blog> blogList) { this.blogList = blogList; }

    static class BlogViewHolder extends RecyclerView.ViewHolder {
        final ItemBlogBinding binding;
        BlogViewHolder(ItemBlogBinding binding) { super(binding.getRoot()); this.binding = binding; }
    }
    @NonNull @Override
    public BlogViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemBlogBinding binding = ItemBlogBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new BlogViewHolder(binding);
    }
    @Override public void onBindViewHolder(@NonNull BlogViewHolder holder, int position) {
        Blog blog = blogList.get(position);
        holder.binding.tvBlogTitle.setText(blog.getTitle());
        holder.binding.tvBlogDate.setText(blog.getDate());
        holder.binding.tvBlogSummary.setText(blog.getContent());
    }
    @Override public int getItemCount() { return blogList.size(); }
}
