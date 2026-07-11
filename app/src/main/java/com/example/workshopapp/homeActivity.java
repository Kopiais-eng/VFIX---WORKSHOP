package com.example.workshopapp;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.viewpager2.widget.ViewPager2;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

public class homeActivity extends AppCompatActivity implements FeedAdapter.OnCategoryClickListener {

    private ViewPager2 viewPager;
    private FeedAdapter adapter;
    private List<VideoPost> videoList;
    private DatabaseReference databaseReference;
    private String targetPostId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        // Check if we are coming from Profile with a specific video to show
        targetPostId = getIntent().getStringExtra("targetPostId");

        // 1. Initialize UI
        viewPager = findViewById(R.id.viewPagerFeed);
        videoList = new ArrayList<>();
        // Note: Ensure your FeedAdapter constructor matches these arguments
        adapter = new FeedAdapter(this, videoList, this);

        // TikTok style vertical orientation
        viewPager.setOrientation(ViewPager2.ORIENTATION_VERTICAL);
        viewPager.setAdapter(adapter);

        // 2. Initialize Navigation Buttons
        setupNavigation();

        // 3. Initialize Firebase Reference
        databaseReference = FirebaseDatabase.getInstance("https://fyp-project-4f7f9-default-rtdb.asia-southeast1.firebasedatabase.app/")
                .getReference("all_posts");

        // 4. Load Data
        fetchAllVideos();
    }

    @Override
    public void onCategoryClick(String category) {
        if (category == null) {
            Toast.makeText(this, "Showing all videos", Toast.LENGTH_SHORT).show();
            fetchAllVideos();
        } else {
            Toast.makeText(this, "Filtering by: " + category, Toast.LENGTH_SHORT).show();
            fetchFilteredVideos(category.toLowerCase());
        }
    }

    private void fetchAllVideos() {
        // We use addValueEventListener to keep the feed updated in real-time
        databaseReference.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                videoList.clear();
                int targetPosition = -1;
                int currentPos = 0;

                for (DataSnapshot postSnapshot : snapshot.getChildren()) {
                    VideoPost post = postSnapshot.getValue(VideoPost.class);
                    if (post != null) {
                        // Ensure the post has its ID from the database key
                        if (post.getPostId() == null || post.getPostId().isEmpty()) {
                            post.setPostId(postSnapshot.getKey());
                        }

                        videoList.add(post);

                        // If deep-linked from profile, find the position
                        if (targetPostId != null && targetPostId.equals(post.getPostId())) {
                            targetPosition = currentPos;
                        }
                        currentPos++;
                    }
                }
                adapter.notifyDataSetChanged();

                // Scroll to target video if it exists
                if (targetPosition != -1) {
                    final int pos = targetPosition;
                    viewPager.post(() -> viewPager.setCurrentItem(pos, false));
                    targetPostId = null;
                }

                if (videoList.isEmpty()) {
                    Toast.makeText(homeActivity.this, "No videos found globally", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e("HOME_FEED", "Database Error: " + error.getMessage());
            }
        });
    }

    private void fetchFilteredVideos(String category) {
        databaseReference.orderByChild("category").equalTo(category)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        videoList.clear();
                        for (DataSnapshot postSnapshot : snapshot.getChildren()) {
                            VideoPost post = postSnapshot.getValue(VideoPost.class);
                            if (post != null) {
                                if (post.getPostId() == null) post.setPostId(postSnapshot.getKey());
                                videoList.add(post);
                            }
                        }
                        adapter.notifyDataSetChanged();
                        viewPager.setCurrentItem(0, false); // Back to top for new results

                        if (videoList.isEmpty()) {
                            Toast.makeText(homeActivity.this, "No videos found for " + category, Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Log.e("HOME_FEED", "Filter Error: " + error.getMessage());
                    }
                });
    }

    private void setupNavigation() {
        findViewById(R.id.workshopButton).setOnClickListener(v -> startActivity(new Intent(this, workshop.class)));
        findViewById(R.id.notificationButton).setOnClickListener(v -> startActivity(new Intent(this, notificationActivity.class)));
        findViewById(R.id.profileButton).setOnClickListener(v -> startActivity(new Intent(this, profile.class)));
        findViewById(R.id.homeButton).setOnClickListener(v -> {
            viewPager.setCurrentItem(0, true); // Scroll back to top
        });
    }
}