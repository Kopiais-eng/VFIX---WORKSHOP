package com.example.workshopapp;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.util.List;

public class VideoAdapter extends RecyclerView.Adapter<VideoAdapter.VideoViewHolder> {

    private Context context;
    private List<VideoPost> videoList;
    private String section; // "posts", "liked", or "saved"

    public VideoAdapter(Context context, List<VideoPost> videoList, String section) {
        this.context = context;
        this.videoList = videoList;
        this.section = section;
    }

    @NonNull
    @Override
    public VideoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.activity_video_adapter, parent, false);
        return new VideoViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull VideoViewHolder holder, int position) {
        VideoPost video = videoList.get(position);

        if (video != null && video.getVideoUrl() != null) {
            Glide.with(context)
                    .asBitmap()
                    .load(video.getVideoUrl())
                    .placeholder(R.drawable.avatar)
                    .centerCrop()
                    .into(holder.thumbnail);

            holder.itemView.setOnClickListener(v -> {
                if ("posts".equals(section)) {
                    // Open Detail Activity for deletion/management
                    Intent intent = new Intent(context, VideoDetailActivity.class);
                    intent.putExtra("videoUrl", video.getVideoUrl());
                    intent.putExtra("title", video.getTitle());
                    intent.putExtra("description", video.getDescription());
                    intent.putExtra("postId", video.getPostId());
                    intent.putExtra("username", video.getUsername());
                    intent.putExtra("fromSection", "posts");
                    context.startActivity(intent);
                } else {
                    // For "liked" or "saved", go back to the Home Feed to watch it
                    Intent intent = new Intent(context, homeActivity.class);
                    intent.putExtra("targetPostId", video.getPostId());
                    context.startActivity(intent);
                }
            });
        }
    }

    @Override
    public int getItemCount() {
        return videoList != null ? videoList.size() : 0;
    }

    public static class VideoViewHolder extends RecyclerView.ViewHolder {
        ImageView thumbnail;

        public VideoViewHolder(@NonNull View itemView) {
            super(itemView);
            thumbnail = itemView.findViewById(R.id.videoThumbnail);
        }
    }
}
