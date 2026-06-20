package com.example.helegram;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Handler;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.MimeTypeMap;
import android.widget.ArrayAdapter;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.google.firebase.auth.FirebaseAuth;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.Locale;

public class MessageAdapter extends ArrayAdapter<Message> {

    private static final int VIEW_TYPE_SENT = 0;
    private static final int VIEW_TYPE_RECEIVED = 1;
    private HashSet<String> selectedMessageIds = new HashSet<>();

    // Audio Playback
    private MediaPlayer mediaPlayer;
    private String currentlyPlayingId = null;
    private ImageButton currentPlayButton = null;
    private SeekBar currentSeekBar = null;
    private TextView currentInfoText = null;
    private final Handler audioHandler = new Handler();
    private boolean isUserSeeking = false;

    public MessageAdapter(Context context, ArrayList<Message> messages) {
        super(context, 0, messages);
    }

    public void setSelectedMessageIds(HashSet<String> selectedMessageIds) {
        this.selectedMessageIds = selectedMessageIds;
        notifyDataSetChanged();
    }

    @Override
    public int getViewTypeCount() {
        return 2;
    }

    @Override
    public int getItemViewType(int position) {
        Message message = getItem(position);
        String myUid = FirebaseAuth.getInstance().getCurrentUser().getUid();
        if (message != null && message.getSenderUid().equals(myUid)) {
            return VIEW_TYPE_SENT;
        } else {
            return VIEW_TYPE_RECEIVED;
        }
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {

        int viewType = getItemViewType(position);
        Message message = getItem(position);

        if (convertView == null) {
            if (viewType == VIEW_TYPE_SENT) {
                convertView = LayoutInflater.from(getContext()).inflate(R.layout.item_message_sent, parent, false);
            } else {
                convertView = LayoutInflater.from(getContext()).inflate(R.layout.item_message_received, parent, false);
            }
        }

        TextView messageText = convertView.findViewById(R.id.messageText);
        TextView timeText = convertView.findViewById(R.id.timeText);
        
        View mediaContainer = convertView.findViewById(R.id.mediaContainer);
        ImageView mediaImageView = convertView.findViewById(R.id.mediaImageView);
        ImageView videoIcon = convertView.findViewById(R.id.videoIcon);
        
        View audioLayout = convertView.findViewById(R.id.audioLayout);
        ImageButton audioPlayButton = convertView.findViewById(R.id.audioPlayButton);
        SeekBar audioSeekBar = convertView.findViewById(R.id.audioSeekBar);
        TextView audioInfoText = convertView.findViewById(R.id.audioInfoText);

        View fileLayout = convertView.findViewById(R.id.fileLayout);
        TextView fileNameText = convertView.findViewById(R.id.fileNameText);
        TextView fileInfoText = convertView.findViewById(R.id.fileInfoText);
        TextView fileExtensionLabel = convertView.findViewById(R.id.fileExtensionLabel);

        if (message != null) {
            mediaContainer.setVisibility(View.GONE);
            videoIcon.setVisibility(View.GONE);
            audioLayout.setVisibility(View.GONE);
            fileLayout.setVisibility(View.GONE);
            messageText.setVisibility(View.VISIBLE);

            String type = message.getMessageType();
            if (type == null) type = "text";

            if (type.equals("text")) {
                messageText.setText(message.getText());
            } else {
                if (message.getText() != null && !message.getText().isEmpty()) {
                    messageText.setVisibility(View.VISIBLE);
                    messageText.setText(message.getText());
                } else {
                    messageText.setVisibility(View.GONE);
                }

                if (type.equals("image") || type.equals("gif") || type.equals("video")) {
                    mediaContainer.setVisibility(View.VISIBLE);
                    Glide.with(getContext())
                            .load(message.getFileUrl())
                            .diskCacheStrategy(DiskCacheStrategy.ALL)
                            .placeholder(android.R.drawable.progress_horizontal)
                            .into(mediaImageView);
                    
                    if (type.equals("video")) {
                        videoIcon.setVisibility(View.VISIBLE);
                        mediaContainer.setOnClickListener(v -> {
                            if (!selectedMessageIds.isEmpty()) toggleSelection(message.getMessageId());
                            else {
                                Intent intent = new Intent(getContext(), FullScreenVideoActivity.class);
                                intent.putExtra("videoUrl", message.getFileUrl());
                                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                                getContext().startActivity(intent);
                            }
                        });
                    } else {
                        mediaContainer.setOnClickListener(v -> {
                            if (!selectedMessageIds.isEmpty()) toggleSelection(message.getMessageId());
                            else {
                                Intent intent = new Intent(getContext(), FullScreenImageActivity.class);
                                intent.putExtra("imageUrl", message.getFileUrl());
                                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                                getContext().startActivity(intent);
                            }
                        });
                    }
                    mediaContainer.setOnLongClickListener(v -> {
                        toggleSelection(message.getMessageId());
                        return true;
                    });

                } else if (type.equals("audio")) {
                    audioLayout.setVisibility(View.VISIBLE);
                    setupAudioPlayer(message, audioPlayButton, audioSeekBar, audioInfoText);
                    
                    // Link current view objects to playback if this is the active track
                    if (message.getMessageId().equals(currentlyPlayingId)) {
                        currentPlayButton = audioPlayButton;
                        currentSeekBar = audioSeekBar;
                        currentInfoText = audioInfoText;
                    }

                    audioLayout.setOnLongClickListener(v -> {
                        toggleSelection(message.getMessageId());
                        return true;
                    });
                    audioLayout.setOnClickListener(v -> {
                        if (!selectedMessageIds.isEmpty()) toggleSelection(message.getMessageId());
                    });
                } else {
                    fileLayout.setVisibility(View.VISIBLE);
                    String fileName = message.getFileName() != null ? message.getFileName() : "Document";
                    fileNameText.setText(fileName);
                    
                    String extensionFromUrl = MimeTypeMap.getFileExtensionFromUrl(message.getFileUrl());
                    if (extensionFromUrl == null || extensionFromUrl.isEmpty()) {
                        int i = fileName.lastIndexOf('.');
                        if (i > 0) extensionFromUrl = fileName.substring(i + 1);
                    }
                    final String finalExtension = extensionFromUrl;
                    
                    String sizeStr = message.getFileSize() != null ? message.getFileSize() : "";
                    String extStr = finalExtension != null ? finalExtension.toUpperCase() : "DOC";
                    
                    fileInfoText.setText(sizeStr.isEmpty() ? extStr : sizeStr + " • " + extStr);
                    fileExtensionLabel.setText(extStr);

                    fileLayout.setOnClickListener(v -> {
                        if (!selectedMessageIds.isEmpty()) toggleSelection(message.getMessageId());
                        else openDocument(message.getFileUrl(), finalExtension);
                    });
                    fileLayout.setOnLongClickListener(v -> {
                        toggleSelection(message.getMessageId());
                        return true;
                    });
                }
            }

            convertView.setOnLongClickListener(v -> {
                toggleSelection(message.getMessageId());
                return true;
            });
            convertView.setOnClickListener(v -> {
                if (!selectedMessageIds.isEmpty()) toggleSelection(message.getMessageId());
            });

            SimpleDateFormat sdf = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());
            timeText.setText(sdf.format(new Date(message.getTimestamp())));

            if (viewType == VIEW_TYPE_SENT) {
                TextView statusText = convertView.findViewById(R.id.statusText);
                messageText.setTextColor(Color.BLACK);
                timeText.setTextColor(Color.parseColor("#80000000"));
                
                if (message.isSeen()) {
                    statusText.setText("✓✓");
                    statusText.setTextColor(Color.parseColor("#CC000000")); 
                } else if (message.isDelivered()) {
                    statusText.setText("✓✓");
                    statusText.setTextColor(Color.parseColor("#80000000")); 
                } else {
                    statusText.setText("✓");
                    statusText.setTextColor(Color.parseColor("#80000000"));
                }
            } else {
                messageText.setTextColor(Color.WHITE);
                timeText.setTextColor(Color.parseColor("#80FFFFFF"));
            }
        }

        if (message != null && selectedMessageIds.contains(message.getMessageId())) {
            convertView.setBackgroundColor(Color.parseColor("#40128C7E"));
        } else {
            convertView.setBackgroundColor(Color.TRANSPARENT);
        }

        return convertView;
    }

    private void toggleSelection(String messageId) {
        if (getContext() instanceof ChatActivity) {
            ((ChatActivity) getContext()).toggleMessageSelection(messageId);
        }
    }

    private void openDocument(String url, String extension) {
        if (url == null || url.isEmpty()) return;
        Uri uri = Uri.parse(url);
        Intent intent = new Intent(Intent.ACTION_VIEW);
        String mimeType = MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension.toLowerCase());
        if (mimeType != null) intent.setDataAndType(uri, mimeType);
        else intent.setData(uri);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            getContext().startActivity(Intent.createChooser(intent, "Open with...").setFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (Exception e) {
            getContext().startActivity(new Intent(Intent.ACTION_VIEW, uri).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        }
    }

    private void setupAudioPlayer(Message message, ImageButton playButton, SeekBar seekBar, TextView infoText) {
        if (message.getMessageId().equals(currentlyPlayingId)) {
            if (mediaPlayer != null && mediaPlayer.isPlaying()) {
                playButton.setImageResource(android.R.drawable.ic_media_pause);
            } else {
                playButton.setImageResource(android.R.drawable.ic_media_play);
            }
        } else {
            playButton.setImageResource(android.R.drawable.ic_media_play);
            seekBar.setProgress(0);
            infoText.setText("0:00");
        }

        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser && currentlyPlayingId != null && currentlyPlayingId.equals(message.getMessageId())) {
                    if (mediaPlayer != null) {
                        mediaPlayer.seekTo(progress);
                        updateTimeText(progress);
                    }
                }
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) { isUserSeeking = true; }
            @Override public void onStopTrackingTouch(SeekBar seekBar) { 
                isUserSeeking = false;
                if (mediaPlayer != null && mediaPlayer.isPlaying()) {
                    startSeekBarUpdate();
                }
            }
        });

        playButton.setOnClickListener(v -> {
            if (!selectedMessageIds.isEmpty()) {
                toggleSelection(message.getMessageId());
            } else {
                if (message.getMessageId().equals(currentlyPlayingId)) {
                    togglePlayPause();
                } else {
                    playAudio(message.getFileUrl(), message.getMessageId(), playButton, seekBar, infoText);
                }
            }
        });
    }

    private void playAudio(String url, String messageId, ImageButton playButton, SeekBar seekBar, TextView infoText) {
        if (mediaPlayer != null) {
            mediaPlayer.stop();
            mediaPlayer.release();
        }

        currentlyPlayingId = messageId;
        currentPlayButton = playButton;
        currentSeekBar = seekBar;
        currentInfoText = infoText;

        mediaPlayer = new MediaPlayer();
        try {
            mediaPlayer.setDataSource(url);
            mediaPlayer.prepareAsync();
            mediaPlayer.setOnPreparedListener(mp -> {
                mp.start();
                playButton.setImageResource(android.R.drawable.ic_media_pause);
                seekBar.setMax(mp.getDuration());
                startSeekBarUpdate();
            });
            mediaPlayer.setOnCompletionListener(mp -> {
                playButton.setImageResource(android.R.drawable.ic_media_play);
                seekBar.setProgress(0);
                infoText.setText("0:00");
                currentlyPlayingId = null;
            });
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void togglePlayPause() {
        if (mediaPlayer != null) {
            if (mediaPlayer.isPlaying()) {
                mediaPlayer.pause();
                if (currentPlayButton != null) currentPlayButton.setImageResource(android.R.drawable.ic_media_play);
            } else {
                mediaPlayer.start();
                if (currentPlayButton != null) currentPlayButton.setImageResource(android.R.drawable.ic_media_pause);
                startSeekBarUpdate();
            }
        }
    }

    private void startSeekBarUpdate() {
        audioHandler.removeCallbacksAndMessages(null);
        audioHandler.post(new Runnable() {
            @Override
            public void run() {
                if (mediaPlayer != null && mediaPlayer.isPlaying() && !isUserSeeking) {
                    int currentPos = mediaPlayer.getCurrentPosition();
                    if (currentSeekBar != null) currentSeekBar.setProgress(currentPos);
                    updateTimeText(currentPos);
                    audioHandler.postDelayed(this, 100);
                }
            }
        });
    }

    private void updateTimeText(int progress) {
        if (currentInfoText != null) {
            int pos = progress / 1000;
            int mins = pos / 60;
            int secs = pos % 60;
            currentInfoText.setText(String.format(Locale.getDefault(), "%d:%02d", mins, secs));
        }
    }
}