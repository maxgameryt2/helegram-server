package com.example.helegram;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.ListView;
import android.text.TextWatcher;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;

public class HomeActivity extends AppCompatActivity {

    private ListView usersListView;

    private FirebaseAuth auth;
    private FirebaseUser currentUser;

    private DatabaseReference usersRef, messagesRef;
    private ValueEventListener usersListener, messagesListener;

    private ArrayList<User> users;
    private UserAdapter adapter;
    private EditText searchBox;
    private ArrayList<User> allUsers;
    
    private final HashMap<String, String> lastMsgsMap = new HashMap<>();
    private final HashMap<String, Long> lastTimesMap = new HashMap<>();
    private final HashMap<String, Integer> unreadCountsMap = new HashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        getWindow().setStatusBarColor(android.graphics.Color.BLACK);
        setContentView(R.layout.activity_home);

        checkAndRequestPermissions();

        auth = FirebaseAuth.getInstance();
        currentUser = auth.getCurrentUser();

        usersListView = findViewById(R.id.usersListView);
        searchBox = findViewById(R.id.searchBox);

        users = new ArrayList<>();
        allUsers = new ArrayList<>();
        adapter = new UserAdapter(this, users);
        usersListView.setAdapter(adapter);

        String dbUrl = "https://helegram-3490f-default-rtdb.asia-southeast1.firebasedatabase.app/";
        usersRef = FirebaseDatabase.getInstance(dbUrl).getReference("users");
        messagesRef = FirebaseDatabase.getInstance(dbUrl).getReference("messages");

        setupListeners();

        findViewById(R.id.settingsButton).setOnClickListener(v -> {
            androidx.appcompat.widget.PopupMenu popup = new androidx.appcompat.widget.PopupMenu(HomeActivity.this, v);
            popup.getMenu().add("Account Settings");
            popup.getMenu().add("Logout");
            
            popup.setOnMenuItemClickListener(item -> {
                String title = item.getTitle().toString();
                if (title.equals("Account Settings")) {
                    startActivity(new Intent(HomeActivity.this, SettingsActivity.class));
                } else if (title.equals("Logout")) {
                    logoutUser();
                }
                return true;
            });
            popup.show();
        });

        searchBox.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterUsers(s.toString());
            }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });

        usersListView.setOnItemClickListener((parent, view, position, id) -> {
            if (position < 0 || position >= users.size()) return;
            User selectedUser = users.get(position);
            Intent intent = new Intent(HomeActivity.this, ChatActivity.class);
            intent.putExtra("uid", selectedUser.getUid());
            intent.putExtra("displayName", selectedUser.getDisplayName());
            startActivity(intent);
        });
    }

    private void checkAndRequestPermissions() {
        ArrayList<String> permissionsToRequest = new ArrayList<>();

        // Notification Permission (Android 13+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(Manifest.permission.POST_NOTIFICATIONS);
            }
        }

        // Storage/Media Permissions
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES) != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(Manifest.permission.READ_MEDIA_IMAGES);
            }
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_VIDEO) != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(Manifest.permission.READ_MEDIA_VIDEO);
            }
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(Manifest.permission.READ_MEDIA_AUDIO);
            }
        } else {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(Manifest.permission.READ_EXTERNAL_STORAGE);
            }
        }

        if (!permissionsToRequest.isEmpty()) {
            ActivityCompat.requestPermissions(this, permissionsToRequest.toArray(new String[0]), 101);
        }
    }

    private void logoutUser() {
        auth.signOut();
        Intent intent = new Intent(HomeActivity.this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void setupListeners() {
        if (currentUser == null) return;
        final String myUid = currentUser.getUid();

        usersListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                allUsers.clear();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    User user = ds.getValue(User.class);
                    if (user != null && user.getUid() != null && !user.getUid().equals(myUid)) {
                        String uid = user.getUid();
                        user.setLastMessage(lastMsgsMap.get(uid));
                        Long time = lastTimesMap.get(uid);
                        user.setLastMessageTime(time != null ? time : 0L);
                        Integer unread = unreadCountsMap.get(uid);
                        user.setUnreadCount(unread != null ? unread : 0);
                        allUsers.add(user);
                    }
                }
                sortAndFilter();
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        };

        messagesListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                lastMsgsMap.clear();
                lastTimesMap.clear();
                unreadCountsMap.clear();
                
                for (DataSnapshot ds : snapshot.getChildren()) {
                    Message m = ds.getValue(Message.class);
                    if (m != null) {
                        String otherUid = null;
                        boolean isIncoming = false;
                        
                        if (myUid.equals(m.getSenderUid())) {
                            otherUid = m.getReceiverUid();
                        } else if (myUid.equals(m.getReceiverUid())) {
                            otherUid = m.getSenderUid();
                            isIncoming = true;
                        }
                        
                        if (otherUid != null) {
                            long time = m.getTimestamp();
                            Long existingTime = lastTimesMap.get(otherUid);
                            if (existingTime == null || time > existingTime) {
                                lastMsgsMap.put(otherUid, m.getText());
                                lastTimesMap.put(otherUid, time);
                            }
                            
                            if (isIncoming && !m.isSeen()) {
                                Integer count = unreadCountsMap.get(otherUid);
                                unreadCountsMap.put(otherUid, (count == null ? 0 : count) + 1);
                            }
                        }
                    }
                }
                
                for (User user : allUsers) {
                    String uid = user.getUid();
                    user.setLastMessage(lastMsgsMap.get(uid));
                    Long time = lastTimesMap.get(uid);
                    user.setLastMessageTime(time != null ? time : 0L);
                    Integer unread = unreadCountsMap.get(uid);
                    user.setUnreadCount(unread != null ? unread : 0);
                }
                
                sortAndFilter();
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        };

        usersRef.addValueEventListener(usersListener);
        messagesRef.addValueEventListener(messagesListener);
    }

    private void sortAndFilter() {
        Collections.sort(allUsers, (u1, u2) -> Long.compare(u2.getLastMessageTime(), u1.getLastMessageTime()));
        filterUsers(searchBox.getText().toString());
    }

    private void filterUsers(String query) {
        String cleanQuery = query.toLowerCase().trim();
        users.clear();
        if (cleanQuery.isEmpty()) {
            users.addAll(allUsers);
        } else {
            for (User user : allUsers) {
                boolean nameMatch = user.getDisplayName() != null && user.getDisplayName().toLowerCase().contains(cleanQuery);
                boolean userMatch = user.getUsername() != null && user.getUsername().toLowerCase().contains(cleanQuery);
                if (nameMatch || userMatch) {
                    users.add(user);
                }
            }
        }
        adapter.notifyDataSetChanged();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (currentUser != null) {
            FirebaseDatabase.getInstance("https://helegram-3490f-default-rtdb.asia-southeast1.firebasedatabase.app/")
                    .getReference("users").child(currentUser.getUid()).child("status").setValue("online");
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (currentUser != null) {
            FirebaseDatabase.getInstance("https://helegram-3490f-default-rtdb.asia-southeast1.firebasedatabase.app/")
                    .getReference("users").child(currentUser.getUid()).child("typingTo").setValue("");
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (currentUser != null) {
            DatabaseReference ref = FirebaseDatabase.getInstance("https://helegram-3490f-default-rtdb.asia-southeast1.firebasedatabase.app/")
                    .getReference("users").child(currentUser.getUid());
            ref.child("status").setValue("offline");
            ref.child("lastSeen").setValue(System.currentTimeMillis());
            ref.child("typingTo").setValue("");
        }
    }
}