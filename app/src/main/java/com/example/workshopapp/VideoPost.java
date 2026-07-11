package com.example.workshopapp;

public class VideoPost {
    public String postId;
    public String videoUrl;
    public String category;
    public String title;
    public String description;
    public String username;
    public long timestamp;

    public VideoPost() {
        // Required for Firebase
    }

    public VideoPost(String postId, String videoUrl, String category, String title, String description, String username, long timestamp) {
        this.postId = postId;
        this.videoUrl = videoUrl;
        this.category = category;
        this.title = title;
        this.description = description;
        this.username = username;
        this.timestamp = timestamp;
    }

    // Getters
    public String getPostId() { return postId; }
    public String getVideoUrl() { return videoUrl; }
    public String getCategory() { return category; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getUsername() { return username; }
    public long getTimestamp() { return timestamp; }

    // Setters (if needed for Firebase)
    public void setPostId(String postId) { this.postId = postId; }
}
