package com.example.helegram;

import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;

import androidx.core.app.NotificationCompat;
import androidx.core.app.RemoteInput;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.FirebaseDatabase;

public class ReplyReceiver extends BroadcastReceiver {

    public static final String KEY_TEXT_REPLY = "key_text_reply";
    private static final String TAG = "HelegramReply";

    @Override
    public void onReceive(Context context, Intent intent) {
        Bundle remoteInput = RemoteInput.getResultsFromIntent(intent);
        if (remoteInput != null) {
            CharSequence replyText = remoteInput.getCharSequence(KEY_TEXT_REPLY);
            String receiverUid = intent.getStringExtra("receiverUid");
            int notifyId = intent.getIntExtra("notifyId", 0);
            
            String senderUid = null;
            if (FirebaseAuth.getInstance().getCurrentUser() != null) {
                senderUid = FirebaseAuth.getInstance().getCurrentUser().getUid();
            }

            Log.d(TAG, "Reply received: " + replyText + " for: " + receiverUid + " from: " + senderUid);

            if (replyText != null && receiverUid != null && senderUid != null) {
                // 1. Send message to Firebase
                Message message = new Message(
                        senderUid,
                        receiverUid,
                        replyText.toString(),
                        System.currentTimeMillis(),
                        false, // Delivered = false
                        false, // Seen = false
                        "text", // messageType
                        null,   // fileUrl
                        null    // fileName
                );

                String dbUrl = "https://helegram-3490f-default-rtdb.asia-southeast1.firebasedatabase.app/";
                
                FirebaseDatabase.getInstance(dbUrl)
                        .getReference("messages")
                        .push()
                        .setValue(message)
                        .addOnSuccessListener(unused -> {
                            Log.d(TAG, "Message pushed from notification");
                            
                            // 2. IMMEDIATE ACKNOWLEDGMENT (Stops the buffering spinner)
                            NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
                            NotificationCompat.Builder builder = new NotificationCompat.Builder(context, MyFirebaseMessagingService.CHANNEL_ID)
                                    .setSmallIcon(R.drawable.ic_notification)
                                    .setContentTitle("Sent")
                                    .setContentText("Message delivered.")
                                    .setPriority(NotificationCompat.PRIORITY_LOW)
                                    .setAutoCancel(true);
                            
                            if (manager != null) {
                                manager.notify(notifyId, builder.build());
                                // Dismiss after short delay
                                new android.os.Handler().postDelayed(() -> manager.cancel(notifyId), 1000);
                            }
                        })
                        .addOnFailureListener(e -> Log.e(TAG, "Failed to push message: " + e.getMessage()));
            } else {
                Log.e(TAG, "Missing data: reply=" + replyText + ", receiver=" + receiverUid + ", sender=" + senderUid);
            }
        }
    }
}