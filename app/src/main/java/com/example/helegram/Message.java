package com.example.helegram;

public class Message {

    private String senderUid;
    private String receiverUid;
    private String text; // message
    private String messageId;
    private long timestamp;

    private boolean delivered;
    private boolean seen;
    
    private boolean deletedBySender;
    private boolean deletedByReceiver;

    // Cloudinary additions
    private String messageType; // text, image, video, document
    private String fileUrl;
    private String fileName;
    private String fileSize; // Added for document info

    public Message() {
    }

    public Message(String senderUid,
                   String receiverUid,
                   String text,
                   long timestamp,
                   boolean delivered,
                   boolean seen,
                   String messageType,
                   String fileUrl,
                   String fileName) {

        this.senderUid = senderUid;
        this.receiverUid = receiverUid;
        this.text = text;
        this.timestamp = timestamp;
        this.delivered = delivered;
        this.seen = seen;
        this.messageType = messageType;
        this.fileUrl = fileUrl;
        this.fileName = fileName;
        this.deletedBySender = false;
        this.deletedByReceiver = false;
    }

    // Getters and Setters
    public String getSenderUid() { return senderUid; }
    public void setSenderUid(String senderUid) { this.senderUid = senderUid; }

    public String getReceiverUid() { return receiverUid; }
    public void setReceiverUid(String receiverUid) { this.receiverUid = receiverUid; }

    public String getText() { return text; }
    public void setText(String text) { this.text = text; }

    public String getMessageId() { return messageId; }
    public void setMessageId(String messageId) { this.messageId = messageId; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

    public boolean isDelivered() { return delivered; }
    public void setDelivered(boolean delivered) { this.delivered = delivered; }

    public boolean isSeen() { return seen; }
    public void setSeen(boolean seen) { this.seen = seen; }

    public boolean isDeletedBySender() { return deletedBySender; }
    public void setDeletedBySender(boolean deletedBySender) { this.deletedBySender = deletedBySender; }

    public boolean isDeletedByReceiver() { return deletedByReceiver; }
    public void setDeletedByReceiver(boolean deletedByReceiver) { this.deletedByReceiver = deletedByReceiver; }

    public String getMessageType() { return messageType; }
    public void setMessageType(String messageType) { this.messageType = messageType; }

    public String getFileUrl() { return fileUrl; }
    public void setFileUrl(String fileUrl) { this.fileUrl = fileUrl; }

    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }

    public String getFileSize() { return fileSize; }
    public void setFileSize(String fileSize) { this.fileSize = fileSize; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Message message = (Message) o;
        return messageId != null ? messageId.equals(message.messageId) : message.messageId == null;
    }

    @Override
    public int hashCode() {
        return messageId != null ? messageId.hashCode() : 0;
    }
}