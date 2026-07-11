package com.example.workshopapp;

import android.os.Bundle;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

// REMOVED: import org.w3c.dom.Comment; <--- THIS WAS THE ERROR

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class commentActivity extends AppCompatActivity {

    private RecyclerView rvComments;
    private CommentAdapter adapter;
    private List<Comment> commentList;
    private EditText etInput;
    private ImageButton btnPost, btnBack;
    private TextView tvTitle;

    private DatabaseReference dbRef;
    private FirebaseAuth mAuth;
    private String targetId, commentType;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_comment);

        targetId = getIntent().getStringExtra("targetId");
        commentType = getIntent().getStringExtra("commentType");

        if (targetId == null || commentType == null) {
            Toast.makeText(this, "Error: Data missing", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        rvComments = findViewById(R.id.rvComments);
        etInput = findViewById(R.id.etCommentInput);
        btnPost = findViewById(R.id.btnPostComment);
        btnBack = findViewById(R.id.btnBackComments);
        tvTitle = findViewById(R.id.tvToolbarTitle);

        // UI Setup based on type
        if ("place".equals(commentType)) {
            tvTitle.setText("Reviews");
            etInput.setHint("Add a review...");
        } else {
            tvTitle.setText("Comments");
            etInput.setHint("Add a comment...");
        }

        commentList = new ArrayList<>();
        adapter = new CommentAdapter(commentList);
        rvComments.setLayoutManager(new LinearLayoutManager(this));
        rvComments.setAdapter(adapter);

        mAuth = FirebaseAuth.getInstance();
        dbRef = FirebaseDatabase.getInstance("https://fyp-project-4f7f9-default-rtdb.asia-southeast1.firebasedatabase.app/").getReference();

        btnBack.setOnClickListener(v -> finish());
        btnPost.setOnClickListener(v -> postComment());

        fetchComments();
    }

    private String getDatabasePath() {
        return "video".equals(commentType) ? "video_comments" : "place_reviews";
    }

    private void fetchComments() {
        dbRef.child(getDatabasePath()).child(targetId).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                commentList.clear();
                for (DataSnapshot data : snapshot.getChildren()) {
                    // This now uses your custom Comment class correctly
                    Comment comment = data.getValue(Comment.class);
                    if (comment != null) commentList.add(comment);
                }
                adapter.notifyDataSetChanged();
                if (!commentList.isEmpty()) {
                    rvComments.smoothScrollToPosition(commentList.size() - 1);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(commentActivity.this, "Error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void postComment() {
        String text = etInput.getText().toString().trim();
        if (text.isEmpty()) return;

        if (mAuth.getCurrentUser() == null) {
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show();
            return;
        }

        String userId = mAuth.getCurrentUser().getUid();
        btnPost.setEnabled(false); // Disable to prevent double posting

        // Fetch username from users table
        dbRef.child("users").child(userId).child("username").get().addOnSuccessListener(snapshot -> {
            String username = snapshot.getValue(String.class);
            if (username == null) username = "Anonymous User";

            // Create new comment object with 4 arguments
            Comment newComment = new Comment(username, text, System.currentTimeMillis(), userId);

            // Use push().getKey() instead of random UUID for better Firebase ordering
            String commentId = dbRef.child(getDatabasePath()).child(targetId).push().getKey();

            if (commentId != null) {
                dbRef.child(getDatabasePath()).child(targetId).child(commentId).setValue(newComment)
                        .addOnSuccessListener(aVoid -> {
                            etInput.setText("");
                            btnPost.setEnabled(true);
                        })
                        .addOnFailureListener(e -> {
                            btnPost.setEnabled(true);
                            Toast.makeText(commentActivity.this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        });
            }
        });
    }
}
