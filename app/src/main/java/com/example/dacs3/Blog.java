package com.example.dacs3;

public class Blog {
    private final String id, title, content, author, date, imageUrl;

    public Blog(String id, String title, String content, String author, String date) {
        this(id, title, content, author, date, "house1.jpg");
    }

    public Blog(String id, String title, String content, String author, String date, String imageUrl) {
        this.id = id; this.title = title; this.content = content;
        this.author = author; this.date = date; this.imageUrl = imageUrl;
    }

    public String getId() { return id; }
    public String getTitle() { return title; }
    public String getContent() { return content; }
    public String getAuthor() { return author; }
    public String getDate() { return date; }
    public String getImageUrl() { return imageUrl; }
}
