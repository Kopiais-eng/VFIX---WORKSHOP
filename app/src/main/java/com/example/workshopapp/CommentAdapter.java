package com.example.workshopapp;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.google.android.material.imageview.ShapeableImageView;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

// REMOVE: import org.w3c.dom.Comment;
// It will now automatically use the Comment class you made in Step 1

public class CommentAdapter extends RecyclerView.Adapter<CommentAdapter.CommentViewHolder> {

    private List<Comment> commentList;

    public CommentAdapter(List<Comment> commentList) {
        this.commentList = commentList;
    }

    @NonNull
    @Override
    public CommentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // FIX: Ensure this is your ITEM layout (the single row), not the activity layout
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.activity_comment_adapter, parent, false);
        return new CommentViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CommentViewHolder holder, int position) {
        Comment comment = commentList.get(position);

        holder.tvUsername.setText(comment.getUsername());
        holder.tvText.setText(comment.getText());

        // Convert timestamp to a readable date
        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault());
        holder.tvTime.setText(sdf.format(new Date(comment.getTimestamp())));

        Glide.with(holder.itemView.getContext())
                .load(R.drawable.avatar) // Ensure avatar.png exists in drawable
                .placeholder(R.drawable.avatar)
                .into(holder.ivUser);
    }

    @Override
    public int getItemCount() {
        return commentList == null ? 0 : commentList.size();
    }

    static class CommentViewHolder extends RecyclerView.ViewHolder {
        ShapeableImageView ivUser;
        TextView tvUsername, tvText, tvTime;

        public CommentViewHolder(@NonNull View itemView) {
            super(itemView);
            ivUser = itemView.findViewById(R.id.ivCommentUser);
            tvUsername = itemView.findViewById(R.id.tvCommentUsername);
            tvText = itemView.findViewById(R.id.tvCommentText);
            tvTime = itemView.findViewById(R.id.tvCommentTime);
        }
    }
}