package com.example.workshopapp;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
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
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

public class login extends AppCompatActivity {

    // Renamed variables slightly to avoid confusion with class names
    EditText emailEdit, passwordEdit;
    Button loginBtn;
    FirebaseAuth mAuth;
    DatabaseReference dbRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login);

        // System padding logic
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // FIXED: Correct initialization (Assignment, not calling on null)
        emailEdit = findViewById(R.id.emailEditText);
        passwordEdit = findViewById(R.id.passwordEditText);
        loginBtn = findViewById(R.id.button);

        mAuth = FirebaseAuth.getInstance();
        dbRef = FirebaseDatabase.getInstance("https://fyp-project-4f7f9-default-rtdb.asia-southeast1.firebasedatabase.app/").getReference("users");

        TextView signupLink = findViewById(R.id.signupLink);
        signupLink.setOnClickListener(v -> {
            startActivity(new Intent(login.this, register.class));
        });

        loginBtn.setOnClickListener(v -> {
            performLogin();
        });
    } // End of onCreate

    // FIXED: Moved this method OUTSIDE of onCreate
    private void performLogin() {
        String userEmail = emailEdit.getText().toString().trim();
        String userPassword = passwordEdit.getText().toString().trim();

        if (userEmail.isEmpty()) {
            emailEdit.setError("Email Is Required");
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(userEmail).matches()) {
            emailEdit.setError("Invalid Email");
            return;
        }

        if (userPassword.length() < 6) {
            passwordEdit.setError("Password Must Be At Least 6 Characters");
            return;
        }

        loginBtn.setEnabled(false);

        mAuth.signInWithEmailAndPassword(userEmail, userPassword)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        checkUserTypeAndRedirect();
                    } else {
                        loginBtn.setEnabled(true);
                        Toast.makeText(login.this,
                                "Login Failed: " + task.getException().getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    // FIXED: Moved this method OUTSIDE of onCreate
    private void checkUserTypeAndRedirect() {
        if (mAuth.getCurrentUser() == null) return;

        String uid = mAuth.getCurrentUser().getUid();

        dbRef.child(uid).child("userType").get().addOnSuccessListener(snapshot -> {
            String userType = snapshot.getValue(String.class);

            if ("workshop".equals(userType)) {
                Toast.makeText(login.this, "Workshop Login Successful", Toast.LENGTH_SHORT).show();
                startActivity(new Intent(login.this, homeActivity.class));
                finish();
            } else {
                // Important: Sign out if it's a traveller trying to use the workshop app
                mAuth.signOut();
                loginBtn.setEnabled(true);
                Toast.makeText(login.this, "Access Denied: This app is for Workshops only.", Toast.LENGTH_LONG).show();
            }
        }).addOnFailureListener(e -> {
            mAuth.signOut();
            loginBtn.setEnabled(true);
            Toast.makeText(login.this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        });
    }
}