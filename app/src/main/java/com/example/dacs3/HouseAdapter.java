package com.example.dacs3;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.dacs3.databinding.ItemHouseBinding;
import java.util.List;
import java.util.Locale;

public class HouseAdapter extends RecyclerView.Adapter<HouseAdapter.HouseViewHolder> {
    public interface OnHouseClickListener { void onHouseClick(House house); }
    private final List<House> houseList;
    private final OnHouseClickListener onItemClick;

    public HouseAdapter(List<House> houseList, OnHouseClickListener onItemClick) {
        this.houseList = houseList; this.onItemClick = onItemClick;
    }

    static class HouseViewHolder extends RecyclerView.ViewHolder {
        final ItemHouseBinding binding;
        HouseViewHolder(ItemHouseBinding binding) { super(binding.getRoot()); this.binding = binding; }
        void bind(House house, OnHouseClickListener listener) {
            binding.tvHouseTitle.setText(house.getTitle());
            binding.tvHouseAddress.setText(house.getAddress());
            binding.tvHousePrice.setText(house.getPrice());
            Float distance = house.getDistanceMeters();
            binding.tvHouseDistance.setVisibility(distance == null ? View.GONE : View.VISIBLE);
            if (distance != null) {
                String text = distance < 1000
                        ? String.format(Locale.getDefault(), "Cách bạn %d m", distance.intValue())
                        : String.format(Locale.getDefault(), "Cách bạn %.1f km", distance / 1000f);
                binding.tvHouseDistance.setText(text);
            }
            binding.ivHouseImage.setImageResource(house.getImageResId());
            binding.getRoot().setOnClickListener(v -> listener.onHouseClick(house));
        }
    }

    @NonNull @Override
    public HouseViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemHouseBinding binding = ItemHouseBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new HouseViewHolder(binding);
    }
    @Override public void onBindViewHolder(@NonNull HouseViewHolder holder, int position) {
        holder.bind(houseList.get(position), onItemClick);
    }
    @Override public int getItemCount() { return houseList.size(); }
}
