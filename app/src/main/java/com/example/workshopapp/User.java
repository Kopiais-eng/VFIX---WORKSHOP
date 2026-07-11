package com.example.workshopapp;

public class User {
    public String username, phone, email, userType;

    public User() {
        // Default constructor required for calls to DataSnapshot.getValue(User.class)
    }

    public User(String username, String phone, String email, String userType) {
        this.username = username;
        this.phone = phone;
        this.email = email;
        this.userType = userType;
    }
}