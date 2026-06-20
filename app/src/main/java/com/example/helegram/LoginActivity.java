package com.example.helegram;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.messaging.FirebaseMessaging;

public class LoginActivity extends AppCompatActivity {

    private EditText emailEditText;
    private EditText passwordEditText;
    private Button loginButton;
    private TextView registerText;

    private FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        getWindow().setStatusBarColor(android.graphics.Color.BLACK);

        setContentView(R.layout.activity_login);

        auth = FirebaseAuth.getInstance();

        emailEditText = findViewById(R.id.emailEditText);
        passwordEditText = findViewById(R.id.passwordEditText);
        loginButton = findViewById(R.id.loginButton);
        registerText = findViewById(R.id.registerText);

        loginButton.setOnClickListener(v -> {

            String email = emailEditText.getText().toString().trim();
            String password = passwordEditText.getText().toString().trim();

            if (TextUtils.isEmpty(email)) {
                emailEditText.setError("Enter Email");
                return;
            }

            if (TextUtils.isEmpty(password)) {
                passwordEditText.setError("Enter Password");
                return;
            }

            auth.signInWithEmailAndPassword(email, password)
                    .addOnCompleteListener(task -> {

                        if (task.isSuccessful()) {

                            String uid = auth.getCurrentUser().getUid();

                            FirebaseMessaging.getInstance().getToken()
                                    .addOnSuccessListener(token -> {

                                        FirebaseDatabase
                                                .getInstance("https://helegram-3490f-default-rtdb.asia-southeast1.firebasedatabase.app/")
                                                .getReference("users")
                                                .child(uid)
                                                .child("fcmToken")
                                                .setValue(token);

                                        FirebaseDatabase
                                                .getInstance("https://helegram-3490f-default-rtdb.asia-southeast1.firebasedatabase.app/")
                                                .getReference("users")
                                                .child(uid)
                                                .child("displayName")
                                                .get()
                                                .addOnSuccessListener(snapshot -> {

                                                    String displayName = snapshot.getValue(String.class);

                                                    if (displayName != null) {
                                                        getSharedPreferences("Helegram", MODE_PRIVATE)
                                                                .edit()
                                                                .putString("displayName", displayName)
                                                                .apply();
                                                    }

                                                    Toast.makeText(
                                                            LoginActivity.this,
                                                            "Login Successful!",
                                                            Toast.LENGTH_SHORT
                                                    ).show();

                                                    Intent intent = new Intent(
                                                            LoginActivity.this,
                                                            HomeActivity.class
                                                    );

                                                    startActivity(intent);
                                                    finish();
                                                });

                                    });

                        } else {

                            Toast.makeText(
                                    LoginActivity.this,
                                    task.getException().getMessage(),
                                    Toast.LENGTH_LONG
                            ).show();

                        }

                    });

        });

        registerText.setOnClickListener(v -> {

            Intent intent = new Intent(
                    LoginActivity.this,
                    RegisterActivity.class
            );

            startActivity(intent);

        });

    }
}