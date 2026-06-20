package com.example.helegram;

import android.annotation.SuppressLint;
import android.app.ProgressDialog;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.provider.OpenableColumns;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.PopupMenu;

import com.bumptech.glide.Glide;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Objects;

public class ChatActivity extends AppCompatActivity {

    private TextView chatTitle, chatStatus, chatAvatarText;
    private ListView messagesListView;
    private EditText messageEditText;
    private ImageButton sendButton, attachmentButton;
    private ImageButton chatMenuButton, deleteButton, backButton;

    private ArrayList<Message> messages;
    private MessageAdapter adapter;
    private HashSet<String> selectedMessageIds = new HashSet<>();

    private DatabaseReference databaseReference;
    private RequestQueue requestQueue;
    private String receiverUid, receiverName, senderUid;

    private ValueEventListener messageListener, typingListener;
    private DatabaseReference receiverRef;

    private UploadRepository uploadRepository;

    private final ActivityResultLauncher<Intent> filePickerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Uri fileUri = result.getData().getData();
                    if (fileUri != null) handleFileSelection(fileUri);
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(android.graphics.Color.BLACK);
        setContentView(R.layout.activity_chat);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);

        uploadRepository = new UploadRepository();
        initViews();
        setupFirebase();
        setupListeners();
    }

    private void initViews() {
        chatTitle = findViewById(R.id.chatTitle);
        chatStatus = findViewById(R.id.chatStatus);
        chatAvatarText = findViewById(R.id.chatAvatarText);
        messagesListView = findViewById(R.id.messagesListView);
        messageEditText = findViewById(R.id.messageEditText);
        sendButton = findViewById(R.id.sendButton);
        attachmentButton = findViewById(R.id.attachmentButton);
        chatMenuButton = findViewById(R.id.chatMenuButton);
        deleteButton = findViewById(R.id.deleteButton);
        backButton = findViewById(R.id.backButton);

        backButton.setOnClickListener(v -> finish());
        attachmentButton.setOnClickListener(v -> showAttachmentMenu());
        sendButton.setOnClickListener(v -> sendMessage("text", null, null, null));

        messages = new ArrayList<>();
        adapter = new MessageAdapter(this, messages);
        messagesListView.setAdapter(adapter);

        receiverUid = getIntent().getStringExtra("uid");
        receiverName = getIntent().getStringExtra("displayName");
        chatTitle.setText(receiverName);
        if (receiverName != null && !receiverName.isEmpty()) {
            chatAvatarText.setText(receiverName.substring(0, 1).toUpperCase());
        }

        messagesListView.setOnItemClickListener((parent, view, position, id) -> {
            if (!selectedMessageIds.isEmpty()) {
                toggleMessageSelection(messages.get(position).getMessageId());
            }
        });

        messagesListView.setOnItemLongClickListener((parent, view, position, id) -> {
            toggleMessageSelection(messages.get(position).getMessageId());
            return true;
        });

        deleteButton.setOnClickListener(this::showDeletePopup);
    }

    private void setupFirebase() {
        senderUid = FirebaseAuth.getInstance().getCurrentUser().getUid();
        String dbUrl = "https://helegram-3490f-default-rtdb.asia-southeast1.firebasedatabase.app/";
        databaseReference = FirebaseDatabase.getInstance(dbUrl).getReference("messages");
        receiverRef = FirebaseDatabase.getInstance(dbUrl).getReference("users").child(receiverUid);
        requestQueue = Volley.newRequestQueue(this);
    }

    private void setupListeners() {
        typingListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                String typingTo = snapshot.child("typingTo").getValue(String.class);
                String profilePic = snapshot.child("profilePicUrl").getValue(String.class);
                if (profilePic != null && !profilePic.isEmpty()) {
                    findViewById(R.id.chatProfileImage).setVisibility(View.VISIBLE);
                    chatAvatarText.setVisibility(View.GONE);
                    Glide.with(ChatActivity.this).load(profilePic).into((android.widget.ImageView) findViewById(R.id.chatProfileImage));
                } else {
                    findViewById(R.id.chatProfileImage).setVisibility(View.GONE);
                    chatAvatarText.setVisibility(View.VISIBLE);
                }
                chatStatus.setText(typingTo != null && typingTo.equals(senderUid) ? "Typing..." : "");
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        };

        messageEditText.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                FirebaseDatabase.getInstance("https://helegram-3490f-default-rtdb.asia-southeast1.firebasedatabase.app/").getReference("users").child(senderUid).child("typingTo").setValue(receiverUid);
            }
            @Override public void afterTextChanged(android.text.Editable s) {
                if (s.toString().trim().isEmpty()) FirebaseDatabase.getInstance("https://helegram-3490f-default-rtdb.asia-southeast1.firebasedatabase.app/").getReference("users").child(senderUid).child("typingTo").setValue("");
            }
        });

        messageListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                messages.clear();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    Message m = ds.getValue(Message.class);
                    if (m != null) {
                        m.setMessageId(ds.getKey());
                        boolean mine = m.getSenderUid().equals(senderUid) && m.getReceiverUid().equals(receiverUid);
                        boolean friend = m.getSenderUid().equals(receiverUid) && m.getReceiverUid().equals(senderUid);
                        if (friend && !m.isSeen()) ds.getRef().child("seen").setValue(true);
                        if ((mine && !m.isDeletedBySender()) || (friend && !m.isDeletedByReceiver())) messages.add(m);
                    }
                }
                adapter.notifyDataSetChanged();
                if (selectedMessageIds.isEmpty()) {
                    messagesListView.post(() -> messagesListView.setSelection(adapter.getCount() - 1));
                }
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        };

        chatMenuButton.setOnClickListener(this::showChatPopup);
    }

    private void showAttachmentMenu() {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        @SuppressLint("InflateParams") View view = LayoutInflater.from(this).inflate(R.layout.layout_attachment_menu, null);
        view.findViewById(R.id.menuImage).setOnClickListener(v -> { openPicker("image/*"); dialog.dismiss(); });
        view.findViewById(R.id.menuVideo).setOnClickListener(v -> { openPicker("video/*"); dialog.dismiss(); });
        view.findViewById(R.id.menuDocument).setOnClickListener(v -> { openPicker("*/*"); dialog.dismiss(); });
        view.findViewById(R.id.menuAudio).setOnClickListener(v -> { openPicker("audio/*"); dialog.dismiss(); });
        dialog.setContentView(view);
        dialog.show();
    }

    private void openPicker(String type) {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType(type);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        filePickerLauncher.launch(intent);
    }

    private void handleFileSelection(Uri uri) {
        String type = getContentResolver().getType(uri);
        long size = FileValidator.getFileSize(this, uri);
        
        // 1. Validate Size based on MimeType
        String error = FileValidator.getValidationError(size, type);
        if (error != null) {
            Toast.makeText(this, error, Toast.LENGTH_LONG).show();
            return;
        }

        // 2. Map MimeType to Helegram Message Types
        String msgType = "document";
        if (type != null) {
            if (type.equals("image/gif")) msgType = "gif";
            else if (type.startsWith("image/")) msgType = "image";
            else if (type.startsWith("video/")) msgType = "video";
            else if (type.startsWith("audio/")) msgType = "audio";
            else if (type.equals("application/zip") || type.equals("application/x-zip-compressed")) msgType = "zip";
            else if (type.contains("pdf")) msgType = "pdf";
        }
        
        uploadFile(uri, msgType);
    }

    private void uploadFile(Uri uri, String msgType) {
        sendButton.setEnabled(false);
        String fileName = getFileName(uri);
        
        ProgressDialog pd = new ProgressDialog(this);
        pd.setTitle("Validating & Uploading...");
        pd.setCancelable(false);
        pd.show();

        byte[] compressedData = null;

        // 3. Intelligent Image Compression (Target 1-3 MB)
        if (msgType.equals("image")) {
            try {
                Bitmap bitmap = MediaStore.Images.Media.getBitmap(getContentResolver(), uri);
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                
                // Start with 80% quality
                int quality = 80;
                bitmap.compress(Bitmap.CompressFormat.JPEG, quality, baos);
                
                // If still over 3MB, reduce quality further (min 40%)
                while (baos.toByteArray().length > 3 * 1024 * 1024 && quality > 40) {
                    baos.reset();
                    quality -= 10;
                    bitmap.compress(Bitmap.CompressFormat.JPEG, quality, baos);
                }
                compressedData = baos.toByteArray();
                Log.d("Helegram", "Compressed image size: " + FileValidator.formatSize(compressedData.length));
            } catch (IOException e) {
                e.printStackTrace();
            }
        }

        final String finalSizeStr = FileValidator.formatSize(
                compressedData != null ? compressedData.length : FileValidator.getFileSize(this, uri)
        );

        UploadRepository.UploadListener listener = new UploadRepository.UploadListener() {
            @Override
            public void onProgress(int progress) {
                pd.setMessage("Uploading: " + progress + "%");
            }

            @Override
            public void onSuccess(String fileUrl) {
                pd.dismiss();
                sendMessage(msgType, fileUrl, fileName, finalSizeStr);
                sendButton.setEnabled(true);
            }

            @Override
            public void onError(String error) {
                pd.dismiss();
                sendButton.setEnabled(true);
                Toast.makeText(ChatActivity.this, "Upload failed: " + error, Toast.LENGTH_SHORT).show();
            }
        };

        if (compressedData != null) uploadRepository.uploadBytes(compressedData, msgType, listener);
        else uploadRepository.uploadFile(uri, msgType, listener);
    }

    private void sendMessage(String type, String fileUrl, String fileName, String fileSize) {
        String text = messageEditText.getText().toString().trim();
        if (text.isEmpty() && type.equals("text")) return;

        Message message = new Message(senderUid, receiverUid, text, System.currentTimeMillis(), false, false, type, fileUrl, fileName);
        message.setFileSize(fileSize);
        databaseReference.push().setValue(message).addOnSuccessListener(unused -> {
            messageEditText.setText("");
            messagesListView.setSelection(adapter.getCount() - 1);
            sendNotification(text.isEmpty() ? "Sent a " + type : text);
        });
    }

    private String getFileName(Uri uri) {
        String result = null;
        if (Objects.equals(uri.getScheme(), "content")) {
            try (Cursor cursor = getContentResolver().query(uri, null, null, null, null)) {
                if (cursor != null && cursor.moveToFirst()) result = cursor.getString(cursor.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME));
            }
        }
        if (result == null) { result = uri.getPath(); int cut = result != null ? result.lastIndexOf('/') : -1; if (cut != -1) result = result.substring(cut + 1); }
        return result;
    }

    private void sendNotification(String text) {
        FirebaseDatabase.getInstance("https://helegram-3490f-default-rtdb.asia-southeast1.firebasedatabase.app/").getReference("users").child(receiverUid).child("fcmToken").get().addOnSuccessListener(snapshot -> {
            String token = snapshot.getValue(String.class);
            if (token == null) return;
            try {
                JSONObject json = new JSONObject();
                String senderName = getSharedPreferences("Helegram", MODE_PRIVATE).getString("displayName", "Helegram User");
                json.put("token", token);
                JSONObject data = new JSONObject();
                data.put("type", "chat_message");
                data.put("senderUid", senderUid);
                data.put("senderName", senderName);
                data.put("message", text);
                json.put("data", data);
                json.put("priority", "high");
                requestQueue.add(new JsonObjectRequest(Request.Method.POST, "https://helegram-server-2.onrender.com/sendNotification", json, r -> {}, e -> {}));
            } catch (JSONException e) { e.printStackTrace(); }
        });
    }

    private void showChatPopup(View v) {
        PopupMenu popup = new PopupMenu(this, v);
        popup.getMenu().add("Clear Chat");
        popup.getMenu().add("Block");
        popup.getMenu().add("Export Chat");
        popup.setOnMenuItemClickListener(item -> {
            String title = item.getTitle().toString();
            if (title.equals("Clear Chat")) clearChat();
            else if (title.equals("Export Chat")) exportChat();
            return true;
        });
        popup.show();
    }

    private void showDeletePopup(View v) {
        if (selectedMessageIds.isEmpty()) return;
        PopupMenu popup = new PopupMenu(this, v);
        popup.getMenu().add("Delete for me");
        popup.getMenu().add("Delete for everyone");
        popup.setOnMenuItemClickListener(item -> {
            String title = item.getTitle().toString();
            ArrayList<Message> toDelete = new ArrayList<>();
            for (Message m : messages) if (selectedMessageIds.contains(m.getMessageId())) toDelete.add(m);
            if (title.equals("Delete for me")) {
                for (Message m : toDelete) deleteForMe(m);
            } else {
                for (Message m : toDelete) deleteForEveryone(m);
            }
            clearSelection();
            return true;
        });
        popup.show();
    }

    private void clearChat() {
        databaseReference.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                java.util.Map<String, Object> updates = new java.util.HashMap<>();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    Message m = ds.getValue(Message.class);
                    if (m != null) {
                        if (m.getSenderUid().equals(senderUid)) updates.put(ds.getKey() + "/deletedBySender", true);
                        else if (m.getReceiverUid().equals(senderUid)) updates.put(ds.getKey() + "/deletedByReceiver", true);
                    }
                }
                databaseReference.updateChildren(updates);
            }
            @Override public void onCancelled(DatabaseError error) {}
        });
    }

    private void exportChat() {
        StringBuilder sb = new StringBuilder();
        for (Message m : messages) sb.append(m.getSenderUid().equals(senderUid) ? "Me" : receiverName).append(": ").append(m.getText()).append("\n");
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_TEXT, sb.toString());
        startActivity(Intent.createChooser(intent, "Export Chat"));
    }

    public void toggleMessageSelection(String id) {
        if (selectedMessageIds.contains(id)) selectedMessageIds.remove(id);
        else selectedMessageIds.add(id);
        deleteButton.setVisibility(selectedMessageIds.isEmpty() ? View.GONE : View.VISIBLE);
        adapter.setSelectedMessageIds(selectedMessageIds);
    }

    private void clearSelection() {
        selectedMessageIds.clear();
        adapter.setSelectedMessageIds(new HashSet<>());
        deleteButton.setVisibility(View.GONE);
    }

    private void deleteForMe(Message m) {
        databaseReference.child(m.getMessageId()).child(m.getSenderUid().equals(senderUid) ? "deletedBySender" : "deletedByReceiver").setValue(true);
    }

    private void deleteForEveryone(Message m) {
        if (m.getSenderUid().equals(senderUid)) databaseReference.child(m.getMessageId()).removeValue();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (senderUid != null) FirebaseDatabase.getInstance("https://helegram-3490f-default-rtdb.asia-southeast1.firebasedatabase.app/").getReference("users").child(senderUid).child("status").setValue("online");
        if (databaseReference != null && messageListener != null) databaseReference.addValueEventListener(messageListener);
        if (receiverRef != null && typingListener != null) receiverRef.addValueEventListener(typingListener);
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (senderUid != null) FirebaseDatabase.getInstance("https://helegram-3490f-default-rtdb.asia-southeast1.firebasedatabase.app/").getReference("users").child(senderUid).child("typingTo").setValue("");
        if (databaseReference != null && messageListener != null) databaseReference.removeEventListener(messageListener);
        if (receiverRef != null && typingListener != null) receiverRef.removeEventListener(typingListener);
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (senderUid != null) {
            DatabaseReference ref = FirebaseDatabase.getInstance("https://helegram-3490f-default-rtdb.asia-southeast1.firebasedatabase.app/").getReference("users").child(senderUid);
            ref.child("status").setValue("offline");
            ref.child("lastSeen").setValue(System.currentTimeMillis());
            ref.child("typingTo").setValue("");
        }
    }
}