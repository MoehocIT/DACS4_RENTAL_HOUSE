package com.example.dacs3;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class BannerAdapter extends RecyclerView.Adapter<BannerAdapter.BannerViewHolder> {
    private final List<Integer> images;

    public BannerAdapter(List<Integer> images) { this.images = images; }

    static class BannerViewHolder extends RecyclerView.ViewHolder {
        final ImageView imageView;
        BannerViewHolder(View view) {
            super(view);
            imageView = view.findViewById(R.id.ivBannerItem);
        }
    }

    @NonNull @Override
    public BannerViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_banner, parent, false);
        return new BannerViewHolder(view);
    }

    @Override public void onBindViewHolder(@NonNull BannerViewHolder holder, int position) {
        holder.imageView.setImageResource(images.get(position));
    }

    @Override public int getItemCount() { return images.size(); }
}
