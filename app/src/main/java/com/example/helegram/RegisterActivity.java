package com.example.helegram;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.messaging.FirebaseMessaging;

import java.util.HashMap;

public class RegisterActivity extends AppCompatActivity {

    private EditText displayNameEditText;
    private EditText usernameEditText;
    private EditText emailEditText;
    private EditText passwordEditText;
    private Button registerButton;

    private FirebaseAuth auth;
    private DatabaseReference usersRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        getWindow().setStatusBarColor(android.graphics.Color.BLACK);
        setContentView(R.layout.activity_register);

        auth = FirebaseAuth.getInstance();
        
        String dbUrl = "https://helegram-3490f-default-rtdb.asia-southeast1.firebasedatabase.app/";
        usersRef = FirebaseDatabase.getInstance(dbUrl).getReference("users");

        displayNameEditText = findViewById(R.id.displayNameEditText);
        usernameEditText = findViewById(R.id.usernameEditText);
        emailEditText = findViewById(R.id.emailEditText);
        passwordEditText = findViewById(R.id.passwordEditText);
        registerButton = findViewById(R.id.registerButton);

        registerButton.setOnClickListener(v -> registerUser());
        
        findViewById(R.id.alreadyHaveAccountText).setOnClickListener(v -> finish());
    }

    private void registerUser() {
        String displayName = displayNameEditText.getText().toString().trim();
        String username = usernameEditText.getText().toString().trim().toLowerCase();
        String email = emailEditText.getText().toString().trim();
        String password = passwordEditText.getText().toString().trim();

        if (TextUtils.isEmpty(displayName)) {
            displayNameEditText.setError("Enter Display Name");
            return;
        }

        if (TextUtils.isEmpty(username)) {
            usernameEditText.setError("Enter Username");
            return;
        }

        if (TextUtils.isEmpty(email)) {
            emailEditText.setError("Enter Email");
            return;
        }

        if (TextUtils.isEmpty(password) || password.length() < 6) {
            passwordEditText.setError("Password must be at least 6 characters");
            return;
        }

        registerButton.setEnabled(false);
        Toast.makeText(this, "Creating account...", Toast.LENGTH_SHORT).show();

        auth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (!task.isSuccessful()) {
                        registerButton.setEnabled(true);
                        Toast.makeText(RegisterActivity.this, task.getException().getMessage(), Toast.LENGTH_LONG).show();
                        return;
                    }

                    String uid = auth.getCurrentUser().getUid();
                    createUserInDatabase(uid, displayName, username, email);
                });
    }

    private void createUserInDatabase(String uid, String name, String username, String email) {
        FirebaseMessaging.getInstance().getToken().addOnSuccessListener(token -> {
            HashMap<String, Object> user = new HashMap<>();
            user.put("uid", uid);
            user.put("displayName", name);
            user.put("username", username);
            user.put("email", email);
            user.put("fcmToken", token);

            usersRef.child(uid).setValue(user).addOnSuccessListener(unused -> {
                getSharedPreferences("Helegram", MODE_PRIVATE).edit().putString("displayName", name).apply();
                Toast.makeText(RegisterActivity.this, "Account Created Successfully!", Toast.LENGTH_SHORT).show();
                Intent intent = new Intent(RegisterActivity.this, HomeActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            }).addOnFailureListener(e -> {
                registerButton.setEnabled(true);
                Toast.makeText(RegisterActivity.this, e.getMessage(), Toast.LENGTH_LONG).show();
            });
        });
    }
}