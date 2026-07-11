package com.example.workshopapp;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.HashMap;
import java.util.Map;

public class register extends AppCompatActivity {

    private EditText usernameEdit, emailEdit, phoneEdit, passwordEdit;
    private FirebaseAuth mAuth;
    private DatabaseReference mDatabase;
    private Button registerBtn;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_resgister);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        mDatabase = FirebaseDatabase.getInstance().getReference();

        // Initialize UI elements
        usernameEdit = findViewById(R.id.usernameEditText);
        emailEdit = findViewById(R.id.emailEditText);
        phoneEdit = findViewById(R.id.phoneEditText);
        passwordEdit = findViewById(R.id.passwordEditText);
        // It's better to find the button even if using android:onClick to manage its state
        registerBtn = findViewById(R.id.button);

        TextView loginLink = findViewById(R.id.loginLink);
        loginLink.setOnClickListener(v -> {
            startActivity(new Intent(register.this, login.class));
        });
    }

    public void createUser(View view) {
        String username = usernameEdit.getText().toString().trim();
        String email = emailEdit.getText().toString().trim();
        String phone = phoneEdit.getText().toString().trim();
        String password = passwordEdit.getText().toString().trim();

        // --- IMPROVEMENT: Detailed Validation ---
        if (TextUtils.isEmpty(username)) {
            usernameEdit.setError("Username is required");
            return;
        }

        if (TextUtils.isEmpty(email) || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailEdit.setError("Enter a valid email address");
            return;
        }

        if (TextUtils.isEmpty(phone)) {
            phoneEdit.setError("Phone number is required");
            return;
        }

        if (password.length() < 6) {
            passwordEdit.setError("Password must be at least 6 characters");
            return;
        }

        // --- IMPROVEMENT: UI Feedback ---
        // Disable button to prevent multiple clicks during network call
        view.setEnabled(false);

        // 1. Create user in Firebase Auth
        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser firebaseUser = mAuth.getCurrentUser();
                        if (firebaseUser != null) {
                            String userId = firebaseUser.getUid();

                            // Ensure your User class has a public no-arg constructor!
                            User user = new User(username, phone, email, "workshop");

                            Map<String, Object> childUpdates = new HashMap<>();
                            childUpdates.put("/users/" + userId, user);

                            // 2. Save to Database under "/users/uid"
                            mDatabase.updateChildren(childUpdates)
                                    .addOnCompleteListener(dbTask -> {
                                        if (dbTask.isSuccessful()) {
                                            Toast.makeText(register.this, "Workshop Registered!", Toast.LENGTH_SHORT).show();

                                            // --- IMPROVEMENT: Navigation Logic ---
                                            Intent intent = new Intent(register.this, frontActivity.class);
                                            // Clear activity stack so user can't press "Back" to return to registration
                                            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                            startActivity(intent);
                                            finish();
                                        } else {
                                            view.setEnabled(true); // Re-enable button on failure
                                            Toast.makeText(register.this, "Database Error: " + dbTask.getException().getMessage(), Toast.LENGTH_SHORT).show();
                                        }
                                    });
                        }
                    } else {
                        view.setEnabled(true); // Re-enable button on failure
                        Toast.makeText(register.this, "Registration Failed: " + task.getException().getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }
}