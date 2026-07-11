package com.example.workshopapp;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

public class profile extends AppCompatActivity {

    private TextView nameTextView, emailTextView;
    private ImageView profileImageView;
    private DatabaseReference databaseReference;
    private FirebaseAuth mAuth;

    // Grid Logic for User's Posts
    private RecyclerView videoRecyclerView;
    private VideoAdapter videoAdapter;
    private List<VideoPost> videoList;

    // Grid Logic for Liked Posts
    private RecyclerView likedRecyclerView;
    private VideoAdapter likedAdapter;
    private List<VideoPost> likedList;

    // Grid Logic for Saved Posts
    private RecyclerView savedRecyclerView;
    private VideoAdapter savedAdapter;
    private List<VideoPost> savedList;

    Button homeButton, workshopButton, notificationButton, profileButton, editButton, saveButton, plusButton, loveButton, createButton;
    ScrollView saveScroll, plusScroll, likeScroll;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_profile);

        // 1. Initialize views
        nameTextView = findViewById(R.id.nameTextView);
        emailTextView = findViewById(R.id.emailTextView);
        profileImageView = findViewById(R.id.imageView2);

        // Setup User's Posts Grid
        videoRecyclerView = findViewById(R.id.videoRecyclerView);
        videoList = new ArrayList<>();
        videoAdapter = new VideoAdapter(this, videoList, "posts"); // Added section "posts"
        videoRecyclerView.setLayoutManager(new GridLayoutManager(this, 3));
        videoRecyclerView.setAdapter(videoAdapter);

        // Setup Liked Posts Grid
        likedRecyclerView = findViewById(R.id.likedRecyclerView);
        likedList = new ArrayList<>();
        likedAdapter = new VideoAdapter(this, likedList, "liked"); // Added section "liked"
        likedRecyclerView.setLayoutManager(new GridLayoutManager(this, 3));
        likedRecyclerView.setAdapter(likedAdapter);

        // Setup Saved Posts Grid
        savedRecyclerView = findViewById(R.id.savedRecyclerView);
        savedList = new ArrayList<>();
        savedAdapter = new VideoAdapter(this, savedList, "saved"); // Added section "saved"
        savedRecyclerView.setLayoutManager(new GridLayoutManager(this, 3));
        savedRecyclerView.setAdapter(savedAdapter);

        homeButton = findViewById(R.id.homeButton);
        workshopButton = findViewById(R.id.workshopButton);
        notificationButton = findViewById(R.id.notificationButton);
        profileButton = findViewById(R.id.profileButton);
        editButton = findViewById(R.id.editButton);

        saveButton = findViewById(R.id.btn_save);
        plusButton = findViewById(R.id.btn_plus);
        loveButton = findViewById(R.id.btn_love);

        saveScroll = findViewById(R.id.save_scroll);
        plusScroll = findViewById(R.id.plus_scroll);
        likeScroll = findViewById(R.id.like_scroll);

        createButton = findViewById(R.id.create_button);

        createButton.setOnClickListener(v -> {
            Intent intent = new Intent(profile.this, uploadVideo.class);
            startActivity(intent);
        });

        saveButton.setOnClickListener(v -> {
            saveScroll.setVisibility(View.VISIBLE);
            plusScroll.setVisibility(View.GONE);
            likeScroll.setVisibility(View.GONE);
        });

        plusButton.setOnClickListener(v -> {
            saveScroll.setVisibility(View.GONE);
            plusScroll.setVisibility(View.VISIBLE);
            likeScroll.setVisibility(View.GONE);
        });

        loveButton.setOnClickListener(v -> {
            saveScroll.setVisibility(View.GONE);
            plusScroll.setVisibility(View.GONE);
            likeScroll.setVisibility(View.VISIBLE);
        });

        // 2. Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        databaseReference = FirebaseDatabase.getInstance("https://fyp-project-4f7f9-default-rtdb.asia-southeast1.firebasedatabase.app/").getReference("users");

        // 3. Fetch User Data
        if (mAuth.getCurrentUser() != null) {
            String userId = mAuth.getCurrentUser().getUid();

            databaseReference.child(userId).addValueEventListener(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    if (snapshot.exists()) {
                        String name = snapshot.child("username").getValue(String.class);
                        String email = snapshot.child("email").getValue(String.class);
                        String profilePicUrl = snapshot.child("profilePic").getValue(String.class);

                        nameTextView.setText(name != null ? name : "N/A");
                        emailTextView.setText(email != null ? email : "N/A");

                        if (profilePicUrl != null && !profilePicUrl.isEmpty()) {
                            Glide.with(profile.this).load(profilePicUrl).placeholder(R.drawable.avatar).into(profileImageView);
                        }

                        // 🎞️ Load User's Posts (with ID fix)
                        videoList.clear();
                        DataSnapshot postsSnapshot = snapshot.child("posts");
                        if (postsSnapshot.exists()) {
                            for (DataSnapshot postSnapshot : postsSnapshot.getChildren()) {
                                VideoPost post = postSnapshot.getValue(VideoPost.class);
                                if (post != null) {
                                    if (post.getPostId() == null || post.getPostId().isEmpty()) {
                                        post.setPostId(postSnapshot.getKey());
                                    }
                                    videoList.add(post);
                                }
                            }
                        }
                        videoAdapter.notifyDataSetChanged();

                        // ❤️ Load Liked Posts (with ID fix)
                        likedList.clear();
                        DataSnapshot likedSnapshot = snapshot.child("liked_posts");
                        if (likedSnapshot.exists()) {
                            for (DataSnapshot postSnapshot : likedSnapshot.getChildren()) {
                                VideoPost post = postSnapshot.getValue(VideoPost.class);
                                if (post != null) {
                                    if (post.getPostId() == null || post.getPostId().isEmpty()) {
                                        post.setPostId(postSnapshot.getKey());
                                    }
                                    likedList.add(post);
                                }
                            }
                        }
                        likedAdapter.notifyDataSetChanged();

                        // 🔖 Load Saved Posts (with ID fix)
                        savedList.clear();
                        DataSnapshot savedSnapshot = snapshot.child("saved_posts");
                        if (savedSnapshot.exists()) {
                            for (DataSnapshot postSnapshot : savedSnapshot.getChildren()) {
                                VideoPost post = postSnapshot.getValue(VideoPost.class);
                                if (post != null) {
                                    if (post.getPostId() == null || post.getPostId().isEmpty()) {
                                        post.setPostId(postSnapshot.getKey());
                                    }
                                    savedList.add(post);
                                }
                            }
                        }
                        savedAdapter.notifyDataSetChanged();
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {
                    Toast.makeText(profile.this, "Error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                }
            });
        }

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.profile_layout), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // 4. Click Listeners
        homeButton.setOnClickListener(v -> startActivity(new Intent(this, homeActivity.class)));
        workshopButton.setOnClickListener(v -> startActivity(new Intent(this, workshop.class)));
        notificationButton.setOnClickListener(v -> startActivity(new Intent(this, notificationActivity.class)));
        editButton.setOnClickListener(v -> startActivity(new Intent(this, editProfile.class)));
    }
}
