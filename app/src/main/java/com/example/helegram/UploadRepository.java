package com.example.helegram;

import android.net.Uri;
import com.cloudinary.android.MediaManager;
import com.cloudinary.android.callback.ErrorInfo;
import com.cloudinary.android.callback.UploadCallback;
import java.util.Map;

public class UploadRepository {

    public interface UploadListener {
        void onProgress(int progress);
        void onSuccess(String fileUrl);
        void onError(String error);
    }

    public void uploadFile(Uri fileUri, String messageType, UploadListener listener) {
        MediaManager.get().upload(fileUri)
                .unsigned(CloudinaryConfig.UPLOAD_PRESET)
                .option("resource_type", messageType.equals("video") ? "video" : "auto")
                .callback(new UploadCallback() {
                    @Override
                    public void onStart(String requestId) { listener.onProgress(0); }

                    @Override
                    public void onProgress(String requestId, long bytes, long totalBytes) {
                        int progress = (int) ((bytes * 100) / totalBytes);
                        listener.onProgress(progress);
                    }

                    @Override
                    public void onSuccess(String requestId, Map resultData) {
                        listener.onSuccess((String) resultData.get("secure_url"));
                    }

                    @Override
                    public void onError(String requestId, ErrorInfo error) {
                        listener.onError(error.getDescription());
                    }

                    @Override
                    public void onReschedule(String requestId, ErrorInfo error) {
                        listener.onError("Upload rescheduled: " + error.getDescription());
                    }
                })
                .dispatch();
    }

    public void uploadBytes(byte[] data, String messageType, UploadListener listener) {
        MediaManager.get().upload(data)
                .unsigned(CloudinaryConfig.UPLOAD_PRESET)
                .option("resource_type", "image")
                .callback(new UploadCallback() {
                    @Override
                    public void onStart(String requestId) { listener.onProgress(0); }

                    @Override
                    public void onProgress(String requestId, long bytes, long totalBytes) {
                        int progress = (int) ((bytes * 100) / totalBytes);
                        listener.onProgress(progress);
                    }

                    @Override
                    public void onSuccess(String requestId, Map resultData) {
                        listener.onSuccess((String) resultData.get("secure_url"));
                    }

                    @Override
                    public void onError(String requestId, ErrorInfo error) {
                        listener.onError(error.getDescription());
                    }

                    @Override
                    public void onReschedule(String requestId, ErrorInfo error) {
                        listener.onError("Rescheduled: " + error.getDescription());
                    }
                })
                .dispatch();
    }
}