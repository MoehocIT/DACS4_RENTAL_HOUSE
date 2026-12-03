package com.example.dacs3;

public class ChatMessage {
    private String text;
    private final boolean fromUser;
    private boolean loading;

    public ChatMessage(String text, boolean fromUser, boolean loading) {
        this.text = text;
        this.fromUser = fromUser;
        this.loading = loading;
    }

    public String getText() { return text; }
    public boolean isFromUser() { return fromUser; }
    public boolean isLoading() { return loading; }
    public void setText(String text) { this.text = text; }
    public void setLoading(boolean loading) { this.loading = loading; }
}
