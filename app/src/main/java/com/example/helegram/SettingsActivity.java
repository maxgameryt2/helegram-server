package com.example.helegram;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.HashMap;

public class SettingsActivity extends AppCompatActivity {

    private EditText nameEditText, emailEditText;
    private Button saveButton;

    private FirebaseUser currentUser;
    private DatabaseReference userRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(android.graphics.Color.BLACK);
        setContentView(R.layout.activity_settings);

        currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) {
            finish();
            return;
        }

        String dbUrl = "https://helegram-3490f-default-rtdb.asia-southeast1.firebasedatabase.app/";
        userRef = FirebaseDatabase.getInstance(dbUrl).getReference("users").child(currentUser.getUid());

        nameEditText = findViewById(R.id.settingsDisplayName);
        emailEditText = findViewById(R.id.settingsEmail);
        saveButton = findViewById(R.id.saveSettingsButton);

        loadUserData();

        findViewById(R.id.backButton).setOnClickListener(v -> finish());
        saveButton.setOnClickListener(v -> saveChanges());
    }

    private void loadUserData() {
        userRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                User user = snapshot.getValue(User.class);
                if (user != null) {
                    nameEditText.setText(user.getDisplayName());
                    emailEditText.setText(user.getEmail());
                }
            }
            @Override public void onCancelled(DatabaseError error) {}
        });
    }

    private void saveChanges() {
        String newName = nameEditText.getText().toString().trim();
        String newEmail = emailEditText.getText().toString().trim();

        if (TextUtils.isEmpty(newName)) {
            nameEditText.setError("Name cannot be empty");
            return;
        }

        saveButton.setEnabled(false);
        saveButton.setText("Saving...");

        updateProfile(newName, newEmail);
    }

    private void updateProfile(String name, String email) {
        HashMap<String, Object> updates = new HashMap<>();
        updates.put("displayName", name);

        if (!email.equals(currentUser.getEmail())) {
            currentUser.updateEmail(email).addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    updates.put("email", email);
                    applyDatabaseUpdates(updates);
                } else {
                    Toast.makeText(SettingsActivity.this, "Email update failed: " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
                    applyDatabaseUpdates(updates);
                }
            });
        } else {
            applyDatabaseUpdates(updates);
        }
    }

    private void applyDatabaseUpdates(HashMap<String, Object> updates) {
        userRef.updateChildren(updates).addOnSuccessListener(unused -> {
            getSharedPreferences("Helegram", MODE_PRIVATE).edit().putString("displayName", (String) updates.get("displayName")).apply();
            Toast.makeText(SettingsActivity.this, "Profile Updated!", Toast.LENGTH_SHORT).show();
            saveButton.setEnabled(true);
            saveButton.setText("Save Changes");
        }).addOnFailureListener(e -> {
            Toast.makeText(SettingsActivity.this, "Database update failed", Toast.LENGTH_SHORT).show();
            saveButton.setEnabled(true);
            saveButton.setText("Save Changes");
        });
    }
}