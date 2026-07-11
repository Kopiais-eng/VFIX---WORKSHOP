package com.example.workshopapp;

public class Comment {
    public String username;
    public String text;
    public long timestamp;
    public String userId;

    public Comment() {

    }

    public Comment(String username, String text, long timestamp, String userId) {
        this.username = username;
        this.text = text;
        this.timestamp = timestamp;
        this.userId = userId;
    }


    public String getUsername()
    {return username;}

    public String getText()
    {return text;}

    public long getTimestamp()
    {return timestamp;}

    public String getUserId()
    {return userId;}

}


