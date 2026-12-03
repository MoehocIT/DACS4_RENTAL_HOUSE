package com.example.dacs3;

import android.os.Bundle;
import android.content.Intent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.dacs3.databinding.ActivityChatBinding;
import com.google.common.util.concurrent.FutureCallback;
import com.google.common.util.concurrent.Futures;
import com.google.firebase.ai.java.ChatFutures;
import com.google.firebase.ai.type.Content;
import com.google.firebase.ai.FirebaseAI;
import com.google.firebase.ai.GenerativeModel;
import com.google.firebase.ai.java.GenerativeModelFutures;
import com.google.firebase.ai.type.GenerativeBackend;
import com.google.firebase.ai.type.GenerateContentResponse;
import com.google.firebase.ai.type.RequestOptions;

public class ChatActivity extends AppCompatActivity {
    private static final String MODEL_NAME = "gemini-4-hydrogen";
    private static final String SYSTEM_INSTRUCTION =
            "Bạn là Trợ lý AI tìm trọ tại Việt Nam. Trả lời bằng tiếng Việt, thân thiện, ngắn gọn và thực tế. " +
            "Hỗ trợ người dùng lập ngân sách, đánh giá hợp đồng, chuẩn bị câu hỏi khi xem phòng và mẹo an toàn. " +
            "Không tự bịa tin phòng, giá hoặc tình trạng phòng; nếu được hỏi tin đang có trong ứng dụng, hướng dẫn mở mục Nhà/phòng. " +
            "Không khẳng định tư vấn pháp lý hay tài chính chuyên môn. Nếu thiếu dữ kiện, hãy hỏi lại.";

    private ActivityChatBinding binding;
    private ChatAdapter adapter;
    private ChatFutures chat;
    private boolean sending;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityChatBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        EdgeToEdge.apply(this, binding.getRoot());

        adapter = new ChatAdapter();
        binding.rvChatMessages.setLayoutManager(new LinearLayoutManager(this));
        binding.rvChatMessages.setAdapter(adapter);
        startNewConversation();
        binding.bottomNavChat.setSelectedItemId(R.id.nav_chat);
        binding.bottomNavChat.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_chat) return true;
            if (id == R.id.nav_home) return openScreen(MainActivity.class);
            if (id == R.id.nav_rooms) return openScreen(RoomsActivity.class);
            if (id == R.id.nav_blog) return openScreen(BlogActivity.class);
            if (id == R.id.nav_profile) return openScreen(ProfileActivity.class);
            return false;
        });

        binding.btnSendMessage.setOnClickListener(v -> sendCurrentMessage());
        binding.etMessage.setOnEditorActionListener((textView, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEND) { sendCurrentMessage(); return true; }
            return false;
        });
        binding.btnNewConversation.setOnClickListener(v -> startNewConversation());
        binding.btnPromptBudget.setOnClickListener(v -> sendSuggestedPrompt("Lập giúp mình ngân sách thuê trọ mỗi tháng."));
        binding.btnPromptChecklist.setOnClickListener(v -> sendSuggestedPrompt("Cho mình checklist cần kiểm tra khi đi xem phòng trọ."));
        binding.btnPromptContract.setOnClickListener(v -> sendSuggestedPrompt("Mình nên chú ý điều gì trong hợp đồng thuê phòng?"));
    }

    private void startNewConversation() {
        Content instructions = new Content.Builder().addText(SYSTEM_INSTRUCTION).build();
        GenerativeModel model = FirebaseAI.getInstance(GenerativeBackend.googleAI()).generativeModel(
                MODEL_NAME, null, null, null, null, instructions, new RequestOptions());
        chat = GenerativeModelFutures.from(model).startChat();
        adapter.clear();
        adapter.addMessage(new ChatMessage("Chào bạn! Mình có thể giúp bạn chuẩn bị tìm phòng trọ, tính ngân sách hoặc xem xét các điều khoản thuê.", false, false));
        scrollToLatest();
    }

    private void sendSuggestedPrompt(String prompt) {
        if (sending) return;
        binding.etMessage.setText(prompt);
        sendCurrentMessage();
    }

    private void sendCurrentMessage() {
        if (sending) return;
        String text = binding.etMessage.getText().toString().trim();
        if (text.isEmpty()) return;
        binding.etMessage.setText("");
        adapter.addMessage(new ChatMessage(text, true, false));
        int responsePosition = adapter.addMessage(new ChatMessage("Đang trả lời…", false, true));
        scrollToLatest();
        setSending(true);

        Content.Builder promptBuilder = new Content.Builder();
        promptBuilder.setRole("user");
        promptBuilder.addText(text);
        Content prompt = promptBuilder.build();
        Futures.addCallback(chat.sendMessage(prompt), new FutureCallback<GenerateContentResponse>() {
            @Override public void onSuccess(GenerateContentResponse response) {
                String answer = response.getText();
                adapter.updateMessage(responsePosition,
                        answer == null || answer.trim().isEmpty() ? "Mình chưa tạo được câu trả lời. Bạn thử hỏi lại nhé." : answer,
                        false);
                setSending(false); scrollToLatest();
            }

            @Override public void onFailure(Throwable error) {
                adapter.updateMessage(responsePosition,
                        "Chưa kết nối được trợ lý AI. Hãy kiểm tra mạng và cấu hình Firebase AI Logic/App Check rồi thử lại.", false);
                setSending(false); scrollToLatest();
            }
        }, getMainExecutor());
    }

    private void setSending(boolean value) {
        sending = value;
        binding.btnSendMessage.setEnabled(!value);
        binding.btnNewConversation.setEnabled(!value);
        binding.etMessage.setEnabled(!value);
        binding.progressSending.setVisibility(value ? View.VISIBLE : View.GONE);
    }

    private void scrollToLatest() {
        if (adapter.getItemCount() > 0) binding.rvChatMessages.scrollToPosition(adapter.getItemCount() - 1);
    }

    private boolean openScreen(Class<?> screen) {
        startActivity(new Intent(this, screen));
        overridePendingTransition(0, 0);
        finish();
        return true;
    }
}
