package com.example.workshopapp;

import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.VideoView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.HashMap;
import java.util.Map;

public class VideoDetailActivity extends AppCompatActivity {

    private VideoView videoView;
    private ProgressBar progressBar;
    private TextView tvTitle, tvDesc;
    private MaterialButton btnAction, btnBack; // Renamed from btnDelete to btnAction
    private DatabaseReference dbRef;
    private String currentUserId;

    private String videoUrl, title, desc, postId, ownerUsername, fromSection;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_video_detail);

        videoView = findViewById(R.id.videoViewDetail);
        progressBar = findViewById(R.id.progressBarDetail);
        tvTitle = findViewById(R.id.tvTitleDetail);
        tvDesc = findViewById(R.id.tvDescDetail);
        btnAction = findViewById(R.id.btnDelete);
        btnBack = findViewById(R.id.btnBack);

        dbRef = FirebaseDatabase.getInstance("https://fyp-project-4f7f9-default-rtdb.asia-southeast1.firebasedatabase.app/").getReference();
        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            currentUserId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        }

        // Get data from Intent
        videoUrl = getIntent().getStringExtra("videoUrl");
        title = getIntent().getStringExtra("title");
        desc = getIntent().getStringExtra("description");
        postId = getIntent().getStringExtra("postId");
        ownerUsername = getIntent().getStringExtra("username");
        fromSection = getIntent().getStringExtra("fromSection"); // "posts", "liked", or "saved"

        tvTitle.setText(title);
        tvDesc.setText(desc);

        videoView.setVideoPath(videoUrl);
        videoView.setOnPreparedListener(mp -> {
            progressBar.setVisibility(View.GONE);
            mp.start();
            mp.setLooping(true);
        });

        setupActionButton();

        btnBack.setOnClickListener(v -> finish());

        btnAction.setOnClickListener(v -> performAction());
    }

    private void setupActionButton() {
        if (currentUserId == null) return;

        if ("liked".equals(fromSection)) {
            btnAction.setText("Unlike");
            btnAction.setVisibility(View.VISIBLE);
        } else if ("saved".equals(fromSection)) {
            btnAction.setText("Unsave");
            btnAction.setVisibility(View.VISIBLE);
        } else {
            // Default: "posts" section - Only show Delete if owner
            dbRef.child("users").child(currentUserId).child("username").get().addOnSuccessListener(snapshot -> {
                String myUsername = snapshot.getValue(String.class);
                if (myUsername != null && myUsername.equals(ownerUsername)) {
                    btnAction.setVisibility(View.VISIBLE);
                }
            });
        }
    }

    private void performAction() {
        if (postId == null || currentUserId == null) return;

        if ("liked".equals(fromSection)) {
            // REMOVE FROM LIKES (Deselect)
            dbRef.child("users").child(currentUserId).child("liked_posts").child(postId).removeValue()
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(this, "Removed from Liked", Toast.LENGTH_SHORT).show();
                        finish();
                    });
        } else if ("saved".equals(fromSection)) {
            // REMOVE FROM SAVES (Deselect)
            dbRef.child("users").child(currentUserId).child("saved_posts").child(postId).removeValue()
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(this, "Removed from Saved", Toast.LENGTH_SHORT).show();
                        finish();
                    });
        } else {
            // DELETE VIDEO FOREVER
            Map<String, Object> childUpdates = new HashMap<>();
            childUpdates.put("/all_posts/" + postId, null);
            childUpdates.put("/users/" + currentUserId + "/posts/" + postId, null);

            dbRef.updateChildren(childUpdates).addOnSuccessListener(aVoid -> {
                Toast.makeText(this, "Video Deleted", Toast.LENGTH_SHORT).show();
                finish();
            });
        }
    }
}
