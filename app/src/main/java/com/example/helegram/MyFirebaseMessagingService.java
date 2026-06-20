package com.example.helegram;

import android.annotation.SuppressLint;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.graphics.BitmapFactory;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

import java.util.Map;

public class MyFirebaseMessagingService extends FirebaseMessagingService {

    private static final String TAG = "HelegramFCM";
    public static final String CHANNEL_ID = "helegram_chat_channel_v17";

    @Override
    public void onNewToken(@NonNull String token) {
        super.onNewToken(token);
        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();
            FirebaseDatabase.getInstance("https://helegram-3490f-default-rtdb.asia-southeast1.firebasedatabase.app/")
                    .getReference("users")
                    .child(uid)
                    .child("fcmToken")
                    .setValue(token);
        }
    }

    @Override
    public void onMessageReceived(@NonNull RemoteMessage remoteMessage) {
        super.onMessageReceived(remoteMessage);
        
        Log.d(TAG, "Message received: " + remoteMessage.getData());

        Map<String, String> data = remoteMessage.getData();
        
        // 1. EXTRACT FROM DATA PAYLOAD (Highest Priority)
        String senderName = data.get("senderName");
        String messageText = data.get("message");
        String senderUid = data.get("senderUid");

        // 2. FALLBACK TO COMMON KEYS
        if (senderName == null) senderName = data.get("title");
        if (messageText == null) messageText = data.get("body");

        // 3. LAST RESORT: NOTIFICATION OBJECT (Only if still null)
        if (remoteMessage.getNotification() != null) {
            if (senderName == null || senderName.isEmpty() || senderName.equals("Helegram")) {
                senderName = remoteMessage.getNotification().getTitle();
            }
            if (messageText == null || messageText.isEmpty() || messageText.equals("New Message")) {
                messageText = remoteMessage.getNotification().getBody();
            }
        }

        // 4. FINAL DEFAULTS
        if (senderName == null) senderName = "Helegram";
        if (messageText == null) messageText = "New Message received";

        // Background delivery tick
        updateDeliveredStatus(senderUid);

        // Show Notification only if backgrounded
        if (!HelegramApp.isAppInForeground()) {
            showNotification(senderUid, senderName, messageText);
        }
    }

    private void updateDeliveredStatus(String senderUid) {
        String myUid = FirebaseAuth.getInstance().getUid();
        if (senderUid != null && myUid != null) {
            FirebaseDatabase.getInstance("https://helegram-3490f-default-rtdb.asia-southeast1.firebasedatabase.app/")
                .getReference("messages")
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        for (DataSnapshot child : snapshot.getChildren()) {
                            Message msg = child.getValue(Message.class);
                            if (msg != null && msg.getSenderUid().equals(senderUid) && msg.getReceiverUid().equals(myUid)) {
                                if (!msg.isDelivered()) child.getRef().child("delivered").setValue(true);
                            }
                        }
                    }
                    @Override public void onCancelled(@NonNull DatabaseError error) {}
                });
        }
    }

    @SuppressLint("MissingPermission")
    private void showNotification(String senderUid, String title, String body) {
        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID, "Helegram Notifications", NotificationManager.IMPORTANCE_HIGH);
            channel.enableLights(true);
            channel.setLockscreenVisibility(NotificationCompat.VISIBILITY_PUBLIC);
            if (manager != null) manager.createNotificationChannel(channel);
        }

        int notifyId = (senderUid != null) ? senderUid.hashCode() : (int) System.currentTimeMillis();

        Intent intent = new Intent(this, MainActivity.class);
        intent.putExtra("uid", senderUid);
        intent.putExtra("displayName", title);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        
        PendingIntent pendingIntent = PendingIntent.getActivity(this, notifyId, intent, 
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification) 
                .setLargeIcon(BitmapFactory.decodeResource(getResources(), R.mipmap.ic_launcher))
                .setColor(android.graphics.Color.parseColor("#00E676"))
                .setContentTitle(title) // Sender Name
                .setContentText(body)  // Actual Message
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_MESSAGE)
                .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC);

        if (manager != null) {
            manager.notify(notifyId, builder.build());
        }
    }
}