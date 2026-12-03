package com.example.dacs3;

import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.dacs3.databinding.ItemFeatureBinding;
import java.util.List;

public class FeatureAdapter extends RecyclerView.Adapter<FeatureAdapter.FeatureViewHolder> {
    public interface OnFeatureClickListener { void onFeatureClick(Feature feature); }
    private final List<Feature> features;
    private final OnFeatureClickListener onItemClick;

    public FeatureAdapter(List<Feature> features, OnFeatureClickListener onItemClick) {
        this.features = features; this.onItemClick = onItemClick;
    }

    static class FeatureViewHolder extends RecyclerView.ViewHolder {
        final ItemFeatureBinding binding;
        FeatureViewHolder(ItemFeatureBinding binding) { super(binding.getRoot()); this.binding = binding; }
        void bind(Feature feature, OnFeatureClickListener listener) {
            binding.tvFeatureTitle.setText(feature.getTitle());
            binding.ivFeatureIcon.setImageResource(feature.getIconResId());
            binding.getRoot().setOnClickListener(v -> listener.onFeatureClick(feature));
        }
    }

    @NonNull @Override
    public FeatureViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemFeatureBinding binding = ItemFeatureBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new FeatureViewHolder(binding);
    }
    @Override public void onBindViewHolder(@NonNull FeatureViewHolder holder, int position) {
        holder.bind(features.get(position), onItemClick);
    }
    @Override public int getItemCount() { return features.size(); }
}
