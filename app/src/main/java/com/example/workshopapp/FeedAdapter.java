package com.example.workshopapp;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.VideoView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.List;

public class FeedAdapter extends RecyclerView.Adapter<FeedAdapter.VideoViewHolder> {

    private List<VideoPost> videoList;
    private Context context;
    private DatabaseReference dbRef;
    private String currentUserId;

    public interface OnCategoryClickListener {void onCategoryClick(String category);
    }
    private OnCategoryClickListener categoryClickListener;

    // Update your constructor to accept the listener
    public FeedAdapter(Context context, List<VideoPost> videoList, OnCategoryClickListener listener) {
        this.context = context;
        this.videoList = videoList;
        this.categoryClickListener = listener;

        // Initialize Database
        this.dbRef = FirebaseDatabase.getInstance("https://fyp-project-4f7f9-default-rtdb.asia-southeast1.firebasedatabase.app/").getReference();

        // Initialize User
        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            this.currentUserId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        }
    }

    @NonNull
    @Override
    public VideoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.activity_feed_adapter, parent, false);
        return new VideoViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull VideoViewHolder holder, int position) {
        holder.setVideoData(videoList.get(position));
    }

    @Override
    public int getItemCount() {
        return videoList.size();
    }

    class VideoViewHolder extends RecyclerView.ViewHolder {
        VideoView videoView;
        TextView tvUsername, tvCategory, tvTitle, tvDescription, tvLikeCount, tvSaveCount, tvCommentCount;
        TextView tabCar, tabBike, tabTowing, tabFYP;
        ProgressBar progressBar;
        MaterialButton btnLike, btnSave, btnComment;

        private void filterFeed(String category) {
            // This is where you would call a method in your homeActivity
            // to update the Firebase Query and refresh the videoList.
            // For an FYP, it's easier to put the ClickListeners in the Activity
            // rather than the Adapter.
        }

        public VideoViewHolder(@NonNull View itemView) {
            super(itemView);
            videoView = itemView.findViewById(R.id.videoView);
            tvUsername = itemView.findViewById(R.id.tvUsername);
            tvCategory = itemView.findViewById(R.id.tvCategory);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvDescription = itemView.findViewById(R.id.tvDescription);
            progressBar = itemView.findViewById(R.id.videoProgressBar);
            btnLike = itemView.findViewById(R.id.btnLike);
            btnSave = itemView.findViewById(R.id.btnSave);
            btnComment = itemView.findViewById(R.id.btnComment);
            tvLikeCount = itemView.findViewById(R.id.tvLikeCount);
            tvSaveCount = itemView.findViewById(R.id.tvSaveCount);
            tvCommentCount = itemView.findViewById(R.id.tvCommentCount);
            tabCar = itemView.findViewById(R.id.tabCar);
            tabBike = itemView.findViewById(R.id.tabBike);
            tabTowing = itemView.findViewById(R.id.tabTowing);
            tabFYP = itemView.findViewById(R.id.tabFYP);
            tabFYP.setOnClickListener(v -> filterFeed(null));
            tabCar.setOnClickListener(v -> categoryClickListener.onCategoryClick("Car"));
            tabBike.setOnClickListener(v -> categoryClickListener.onCategoryClick("Bike"));
            tabTowing.setOnClickListener(v -> categoryClickListener.onCategoryClick("Towing"));
            tabFYP.setOnClickListener(v -> categoryClickListener.onCategoryClick(null));
        }

        void setVideoData(VideoPost videoPost) {
            tvTitle.setText(videoPost.getTitle());
            tvDescription.setText(videoPost.getDescription());
            tvCategory.setText("#" + videoPost.getCategory());
            tabCar.setTextColor(0xBBFFFFFF);
            tabBike.setTextColor(0xBBFFFFFF);
            tabTowing.setTextColor(0xBBFFFFFF);
            tabFYP.setTextColor(0xBBFFFFFF);

            String category = videoPost.getCategory();
            if ("car".equalsIgnoreCase(category)) {
                tabCar.setTextColor(0xFFFFFFFF); // Solid White
                tabCar.setTextSize(18); // Make it slightly bigger
            } else if ("bike".equalsIgnoreCase(category)) {
                tabBike.setTextColor(0xFFFFFFFF);
                tabBike.setTextSize(18);
            } else if ("towing".equalsIgnoreCase(category)) {
                tabTowing.setTextColor(0xFFFFFFFF);
                tabTowing.setTextSize(18);
            }


            if (videoPost.getUsername() != null) {
                tvUsername.setText("@" + videoPost.getUsername());
            } else {
                tvUsername.setText("@anonymous");
            }

            videoView.setVideoPath(videoPost.getVideoUrl());

            videoView.setOnPreparedListener(mp -> {
                progressBar.setVisibility(View.GONE);
                mp.start();
                mp.setLooping(true);

                float videoRatio = mp.getVideoWidth() / (float) mp.getVideoHeight();
                float screenRatio = videoView.getWidth() / (float) videoView.getHeight();
                float scale = videoRatio / screenRatio;
                if (scale >= 1f) {
                    videoView.setScaleX(scale);
                } else {
                    videoView.setScaleY(1f / scale);
                }
            });

            videoView.setOnErrorListener((mp, what, extra) -> {
                progressBar.setVisibility(View.GONE);
                return false;
            });

            if (currentUserId != null && videoPost.getPostId() != null) {
                updateLikeStatus(videoPost.getPostId());
                updateSaveStatus(videoPost.getPostId());
                updateCommentCount(videoPost.getPostId());

                btnLike.setOnClickListener(v -> toggleLike(videoPost));
                btnSave.setOnClickListener(v -> toggleSave(videoPost));

                // CONNECT TO COMMENT ACTIVITY WITH "video" TYPE
                btnComment.setOnClickListener(v -> {
                    Intent intent = new Intent(context, commentActivity.class);
                    intent.putExtra("targetId", videoPost.getPostId());
                    intent.putExtra("commentType", "video");
                    context.startActivity(intent);
                });
            }
        }

        private void updateCommentCount(String postId) {
            dbRef.child("video_comments").child(postId).addValueEventListener(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    tvCommentCount.setText(String.valueOf(snapshot.getChildrenCount()));
                }
                @Override public void onCancelled(@NonNull DatabaseError error) {}
            });
        }

        private void updateLikeStatus(String postId) {
            dbRef.child("users").child(currentUserId).child("liked_posts").child(postId)
                    .addValueEventListener(new ValueEventListener() {
                        @Override
                        public void onDataChange(@NonNull DataSnapshot snapshot) {
                            btnLike.setChecked(snapshot.exists());
                        }
                        @Override public void onCancelled(@NonNull DatabaseError error) {}
                    });

            dbRef.child("all_posts").child(postId).child("likes")
                    .addValueEventListener(new ValueEventListener() {
                        @Override
                        public void onDataChange(@NonNull DataSnapshot snapshot) {
                            tvLikeCount.setText(String.valueOf(snapshot.getChildrenCount()));
                        }
                        @Override public void onCancelled(@NonNull DatabaseError error) {}
                    });
        }

        private void updateSaveStatus(String postId) {
            dbRef.child("users").child(currentUserId).child("saved_posts").child(postId)
                    .addValueEventListener(new ValueEventListener() {
                        @Override
                        public void onDataChange(@NonNull DataSnapshot snapshot) {
                            btnSave.setChecked(snapshot.exists());
                        }
                        @Override public void onCancelled(@NonNull DatabaseError error) {}
                    });

            dbRef.child("all_posts").child(postId).child("saves")
                    .addValueEventListener(new ValueEventListener() {
                        @Override
                        public void onDataChange(@NonNull DataSnapshot snapshot) {
                            tvSaveCount.setText(String.valueOf(snapshot.getChildrenCount()));
                        }
                        @Override public void onCancelled(@NonNull DatabaseError error) {}
                    });
        }

        private void toggleLike(VideoPost videoPost) {
            DatabaseReference likeRef = dbRef.child("users").child(currentUserId).child("liked_posts").child(videoPost.getPostId());
            DatabaseReference globalLikeRef = dbRef.child("all_posts").child(videoPost.getPostId()).child("likes").child(currentUserId);

            likeRef.addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    if (snapshot.exists()) {
                        likeRef.removeValue();
                        globalLikeRef.removeValue();
                    } else {
                        likeRef.setValue(videoPost);
                        globalLikeRef.setValue(true);
                    }
                }
                @Override public void onCancelled(@NonNull DatabaseError error) {}
            });
        }

        private void toggleSave(VideoPost videoPost) {
            DatabaseReference saveRef = dbRef.child("users").child(currentUserId).child("saved_posts").child(videoPost.getPostId());
            DatabaseReference globalSaveRef = dbRef.child("all_posts").child(videoPost.getPostId()).child("saves").child(currentUserId);

            saveRef.addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    if (snapshot.exists()) {
                        saveRef.removeValue();
                        globalSaveRef.removeValue();
                    } else {
                        saveRef.setValue(videoPost);
                        globalSaveRef.setValue(true);
                    }
                }
                @Override public void onCancelled(@NonNull DatabaseError error) {}
            });
        }
    }
}
