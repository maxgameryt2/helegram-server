package com.example.helegram;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

public class UserAdapter extends ArrayAdapter<User> {

    public UserAdapter(Context context, ArrayList<User> users) {
        super(context, 0, users);
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {

        if (convertView == null) {
            convertView = LayoutInflater.from(getContext())
                    .inflate(R.layout.item_user, parent, false);
        }

        User user = getItem(position);

        TextView avatarText = convertView.findViewById(R.id.avatarText);
        TextView nameText = convertView.findViewById(R.id.nameText);
        TextView statusText = convertView.findViewById(R.id.statusText);
        TextView unreadCounter = convertView.findViewById(R.id.unreadCounter);
        TextView timeText = convertView.findViewById(R.id.timeText);

        if (user != null) {
            nameText.setText(user.getDisplayName() != null ? user.getDisplayName() : "Unknown User");
            
            // Show last message
            String lastMsg = user.getLastMessage();
            if (lastMsg == null || lastMsg.isEmpty()) {
                statusText.setText("No messages yet");
                timeText.setText("");
            } else {
                statusText.setText(lastMsg);
                if (user.getLastMessageTime() > 0) {
                    SimpleDateFormat sdf = new SimpleDateFormat("hh:mm a", Locale.getDefault());
                    timeText.setText(sdf.format(new Date(user.getLastMessageTime())));
                } else {
                    timeText.setText("");
                }
            }

            // Unread count
            if (user.getUnreadCount() > 0) {
                unreadCounter.setVisibility(View.VISIBLE);
                unreadCounter.setText(String.valueOf(user.getUnreadCount()));
            } else {
                unreadCounter.setVisibility(View.GONE);
            }

            if (user.getDisplayName() != null && user.getDisplayName().length() > 0) {
                avatarText.setText(user.getDisplayName().substring(0, 1).toUpperCase());
            } else {
                avatarText.setText("?");
            }
        }

        return convertView;
    }
}