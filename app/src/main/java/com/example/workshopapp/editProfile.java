package com.example.workshopapp;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.HashMap;
import java.util.Map;

public class editProfile extends AppCompatActivity {
    private ShapeableImageView imageView;
    private DatabaseReference databaseReference;
    private FirebaseAuth mAuth;
    private StorageReference storageReference;
    TextInputLayout editName, editPhone;
    Button changeAvatar, saveButton ;

    // Modern way to handle activity results
    private final ActivityResultLauncher<Intent> pickImageLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null && result.getData().getData() != null) {
                    Uri imageUri = result.getData().getData();
                    uploadImageToFirebase(imageUri);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_profile);

        imageView = findViewById(R.id.imageView);
        editName = findViewById(R.id.editName);
        editPhone = findViewById(R.id.editPhone);
        changeAvatar = findViewById(R.id.changeAvatar);
        saveButton = findViewById(R.id.saveButton);

        mAuth = FirebaseAuth.getInstance();
        storageReference = FirebaseStorage.getInstance().getReference("pictures");
        databaseReference = FirebaseDatabase.getInstance("https://fyp-project-4f7f9-default-rtdb.asia-southeast1.firebasedatabase.app/").getReference("users");

        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser != null) {
            loadUserData(currentUser.getUid());

            changeAvatar.setOnClickListener(v -> openFileChooser());
            saveButton.setOnClickListener(v -> updateUserProfile(currentUser.getUid()));
        }
    }

    private void openFileChooser() {
        Intent intent = new Intent(Intent.ACTION_PICK);
        intent.setType("image/*");
        pickImageLauncher.launch(intent);
    }

    private void uploadImageToFirebase(Uri imageUri) {
        if (mAuth.getCurrentUser() == null) return;

        StorageReference fileReference = storageReference.child(mAuth.getCurrentUser().getUid() + "/profile.jpg");

        fileReference.putFile(imageUri)
                .addOnSuccessListener(taskSnapshot -> fileReference.getDownloadUrl().addOnSuccessListener(uri -> {
                    String imageUrl = uri.toString();
                    databaseReference.child(mAuth.getCurrentUser().getUid()).child("profilePic").setValue(imageUrl);
                    Glide.with(this).load(imageUrl).into(imageView);
                    Toast.makeText(this, "Avatar updated!", Toast.LENGTH_SHORT).show();
                }))
                .addOnFailureListener(e -> Toast.makeText(this, "Upload failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void loadUserData(String userId) {
        databaseReference.child(userId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    if (snapshot.hasChild("profilePic")) {
                        String imageUrl = snapshot.child("profilePic").getValue(String.class);
                        Glide.with(editProfile.this).load(imageUrl).into(imageView);
                    }
                    String name = snapshot.child("username").getValue(String.class);
                    String phone = snapshot.child("phone").getValue(String.class);

                    if(editName.getEditText() != null) editName.getEditText().setText(name);
                    if(editPhone.getEditText() != null) editPhone.getEditText().setText(phone);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(editProfile.this, "Failed to load data.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void updateUserProfile(String userId) {
        String newName = editName.getEditText().getText().toString().trim();
        String newPhone = editPhone.getEditText().getText().toString().trim();

        if (newName.isEmpty() || newPhone.isEmpty()) {
            Toast.makeText(this, "All fields must be filled", Toast.LENGTH_SHORT).show();
            return;
        }

        Map<String, Object> updates = new HashMap<>();
        updates.put("username", newName);
        updates.put("phone", newPhone);

        databaseReference.child(userId).updateChildren(updates)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(editProfile.this, "Profile Updated!", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e -> Toast.makeText(editProfile.this, "Update failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }
}
