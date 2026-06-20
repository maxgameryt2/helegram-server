package com.example.helegram;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.messaging.FirebaseMessaging;

public class MainActivity extends AppCompatActivity {

    private FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        auth = FirebaseAuth.getInstance();
        FirebaseUser user = auth.getCurrentUser();

        if (user != null) {
            FirebaseMessaging.getInstance().getToken()
                    .addOnSuccessListener(token -> {

                        FirebaseDatabase
                                .getInstance("https://helegram-3490f-default-rtdb.asia-southeast1.firebasedatabase.app/")
                                .getReference("users")
                                .child(user.getUid())
                                .child("fcmToken")
                                .setValue(token);

                        // Check if opened from a notification
                        String senderUid = getIntent().getStringExtra("uid");
                        String senderName = getIntent().getStringExtra("displayName");

                        if (senderUid != null) {
                            Intent intent = new Intent(MainActivity.this, ChatActivity.class);
                            intent.putExtra("uid", senderUid);
                            intent.putExtra("displayName", senderName);
                            startActivity(intent);
                        } else {
                            startActivity(new Intent(MainActivity.this, HomeActivity.class));
                        }
                        finish();
                    });

        } else {
            startActivity(new Intent(MainActivity.this, LoginActivity.class));
            finish();
        }
    }
}