package com.example.dacs3;

import android.graphics.Color;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.example.dacs3.databinding.ItemChatMessageBinding;
import java.util.ArrayList;
import java.util.List;

public class ChatAdapter extends RecyclerView.Adapter<ChatAdapter.MessageViewHolder> {
    private final List<ChatMessage> messages = new ArrayList<>();

    static class MessageViewHolder extends RecyclerView.ViewHolder {
        final ItemChatMessageBinding binding;
        MessageViewHolder(ItemChatMessageBinding binding) {
            super(binding.getRoot()); this.binding = binding;
        }
    }

    @NonNull @Override
    public MessageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemChatMessageBinding binding = ItemChatMessageBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new MessageViewHolder(binding);
    }

    @Override public void onBindViewHolder(@NonNull MessageViewHolder holder, int position) {
        ChatMessage message = messages.get(position);
        holder.binding.tvMessage.setText(message.getText());
        holder.binding.tvMessage.setTextColor(message.isFromUser() ? Color.WHITE : Color.rgb(35, 48, 40));
        holder.binding.messageCard.setCardBackgroundColor(ContextCompat.getColor(holder.itemView.getContext(),
                message.isFromUser() ? R.color.itro_green : R.color.white));
        holder.binding.tvMessage.setAlpha(message.isLoading() ? 0.65f : 1f);
        LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) holder.binding.messageCard.getLayoutParams();
        params.gravity = message.isFromUser() ? Gravity.END : Gravity.START;
        holder.binding.messageCard.setLayoutParams(params);
    }

    @Override public int getItemCount() { return messages.size(); }

    public int addMessage(ChatMessage message) {
        messages.add(message);
        int position = messages.size() - 1;
        notifyItemInserted(position);
        return position;
    }

    public void updateMessage(int position, String text, boolean loading) {
        if (position < 0 || position >= messages.size()) return;
        ChatMessage message = messages.get(position);
        message.setText(text); message.setLoading(loading);
        notifyItemChanged(position);
    }

    public void clear() {
        int count = messages.size(); messages.clear();
        if (count > 0) notifyItemRangeRemoved(0, count);
    }
}
