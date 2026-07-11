package com.example.workshopapp;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.bumptech.glide.Glide;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class uploadVideo extends AppCompatActivity {
    private Button cancelButton, btnSelect, btnUpload;
    private EditText titleEdit, descriptionEdit;
    private StorageReference storageReference;
    private DatabaseReference databaseReference;
    private LinearProgressIndicator progressIndicator;
    private Uri videoUri;
    private ImageView imageView;
    private MaterialButtonToggleGroup categoryToggleGroup;
    private FirebaseAuth mAuth;

    private final ActivityResultLauncher<Intent> pickVideoLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    videoUri = result.getData().getData();
                    btnUpload.setEnabled(true);
                    Glide.with(this).load(videoUri).into(imageView);
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_upload_video);

        cancelButton = findViewById(R.id.cancel_button);
        imageView = findViewById(R.id.image_preview);
        progressIndicator = findViewById(R.id.progress_indicator);
        btnSelect = findViewById(R.id.select_video);
        btnUpload = findViewById(R.id.upload_video);
        categoryToggleGroup = findViewById(R.id.categoryToggleGroup);
        titleEdit = findViewById(R.id.title);
        descriptionEdit = findViewById(R.id.description);
        MaterialToolbar toolbar = findViewById(R.id.toolbar);

        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayShowTitleEnabled(false);

        mAuth = FirebaseAuth.getInstance();
        storageReference = FirebaseStorage.getInstance().getReference();
        FirebaseDatabase db = FirebaseDatabase.getInstance("https://fyp-project-4f7f9-default-rtdb.asia-southeast1.firebasedatabase.app/");
        databaseReference = db.getReference();

        cancelButton.setOnClickListener(v -> finish());

        btnSelect.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.setType("video/*");
            pickVideoLauncher.launch(intent);
        });

        btnUpload.setOnClickListener(v -> {
            if (mAuth.getCurrentUser() == null) return;

            int checkedId = categoryToggleGroup.getCheckedButtonId();
            String titleText = titleEdit.getText().toString().trim();
            String descText = descriptionEdit.getText().toString().trim();

            if (videoUri == null || checkedId == View.NO_ID || titleText.isEmpty()) {
                Toast.makeText(this, "Complete all fields first", Toast.LENGTH_SHORT).show();
                return;
            }

            String category = "others";
            if (checkedId == R.id.buttonBike) category = "bike";
            else if (checkedId == R.id.buttonCar) category = "car";

            String userId = mAuth.getCurrentUser().getUid();
            String finalCategory = category;

            databaseReference.child("users").child(userId).child("username")
                    .addListenerForSingleValueEvent(new ValueEventListener() {
                        @Override
                        public void onDataChange(@NonNull DataSnapshot snapshot) {
                            String username = snapshot.getValue(String.class);
                            if (username == null) username = "Anonymous";

                            performVideoUpload(videoUri, finalCategory, titleText, descText, username, userId);
                        }

                        @Override
                        public void onCancelled(@NonNull DatabaseError error) {
                            Toast.makeText(uploadVideo.this, "Error fetching user info", Toast.LENGTH_SHORT).show();
                        }
                    });
        });

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }

    private void performVideoUpload(Uri uri, String category, String title, String desc, String username, String userId) {
        progressIndicator.setVisibility(View.VISIBLE);
        btnUpload.setEnabled(false);

        String postID = UUID.randomUUID().toString();
        StorageReference fileRef = storageReference.child("videos/" + userId + "/" + postID);

        fileRef.putFile(uri)
                .addOnSuccessListener(taskSnapshot -> fileRef.getDownloadUrl().addOnSuccessListener(downloadUri -> {
                    String url = downloadUri.toString();

                    VideoPost newPost = new VideoPost(postID, url, category, title, desc, username, System.currentTimeMillis());

                    // Prepare the updates
                    Map<String, Object> childUpdates = new HashMap<>();
                    childUpdates.put("/users/" + userId + "/posts/" + postID, newPost);
                    childUpdates.put("/all_posts/" + postID, newPost);

                    // CREATE NOTIFICATION
                    String notifId = UUID.randomUUID().toString();
                    NotificationModel notification = new NotificationModel(
                            "Video Uploaded",
                            "Your video '" + title + "' has been posted successfully!",
                            System.currentTimeMillis(),
                            "upload"
                    );
                    childUpdates.put("/notifications/" + userId + "/" + notifId, notification);

                    databaseReference.updateChildren(childUpdates)
                            .addOnSuccessListener(aVoid -> {
                                progressIndicator.setVisibility(View.INVISIBLE);
                                Toast.makeText(uploadVideo.this, "Video Posted!", Toast.LENGTH_SHORT).show();
                                finish();
                            })
                            .addOnFailureListener(e -> {
                                progressIndicator.setVisibility(View.INVISIBLE);
                                btnUpload.setEnabled(true);
                            });
                }))
                .addOnProgressListener(snapshot -> {
                    double progress = (100.0 * snapshot.getBytesTransferred()) / snapshot.getTotalByteCount();
                    progressIndicator.setProgress((int) progress);
                });
    }
}
