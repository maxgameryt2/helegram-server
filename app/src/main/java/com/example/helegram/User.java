package com.example.helegram;

public class User {
    private String uid;
    private String displayName;
    private String username;
    private String email;
    private String fcmToken;
    private String status;
    private Long lastSeen;
    private String typingTo;

    private String lastMessage;
    private long lastMessageTime;
    private int unreadCount;

    public User() {
    }

    public User(String uid, String displayName, String username, String email, String fcmToken) {
        this.uid = uid;
        this.displayName = displayName;
        this.username = username;
        this.email = email;
        this.fcmToken = fcmToken;
    }

    public String getUid() { return uid; }
    public void setUid(String uid) { this.uid = uid; }

    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getFcmToken() { return fcmToken; }
    public void setFcmToken(String fcmToken) { this.fcmToken = fcmToken; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Long getLastSeen() { return lastSeen; }
    public void setLastSeen(Long lastSeen) { this.lastSeen = lastSeen; }

    public String getTypingTo() { return typingTo; }
    public void setTypingTo(String typingTo) { this.typingTo = typingTo; }

    public String getLastMessage() { return lastMessage; }
    public void setLastMessage(String lastMessage) { this.lastMessage = lastMessage; }

    public long getLastMessageTime() { return lastMessageTime; }
    public void setLastMessageTime(long lastMessageTime) { this.lastMessageTime = lastMessageTime; }

    public int getUnreadCount() { return unreadCount; }
    public void setUnreadCount(int unreadCount) { this.unreadCount = unreadCount; }
}