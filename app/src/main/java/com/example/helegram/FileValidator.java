package com.example.helegram;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;
import java.text.DecimalFormat;

public class FileValidator {

    // Size Limits in Bytes
    public static final long LIMIT_IMAGE = 10 * 1024 * 1024; // 10 MB
    public static final long LIMIT_GIF = 15 * 1024 * 1024;   // 15 MB
    public static final long LIMIT_VIDEO = 50 * 1024 * 1024; // 50 MB
    public static final long LIMIT_AUDIO = 25 * 1024 * 1024; // 25 MB
    public static final long LIMIT_DOC = 25 * 1024 * 1024;   // 25 MB
    public static final long LIMIT_ZIP = 50 * 1024 * 1024;   // 50 MB

    public static long getFileSize(Context context, Uri uri) {
        long size = 0;
        try (Cursor cursor = context.getContentResolver().query(uri, null, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int sizeIndex = cursor.getColumnIndexOrThrow(OpenableColumns.SIZE);
                size = cursor.getLong(sizeIndex);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return size;
    }

    public static String formatSize(long size) {
        if (size <= 0) return "0 B";
        final String[] units = new String[]{"B", "KB", "MB", "GB"};
        int digitGroups = (int) (Math.log10(size) / Math.log10(1024));
        return new DecimalFormat("#,##0.1").format(size / Math.pow(1024, digitGroups)) + " " + units[digitGroups];
    }

    public static String getValidationError(long size, String mimeType) {
        if (mimeType == null) return null;

        String genericError = "failed to upload file is bigger than expected";

        if (mimeType.equals("image/gif")) {
            if (size > LIMIT_GIF) return genericError;
        } else if (mimeType.startsWith("image/")) {
            if (size > LIMIT_IMAGE) return genericError;
        } else if (mimeType.startsWith("video/")) {
            if (size > LIMIT_VIDEO) return genericError;
        } else if (mimeType.startsWith("audio/")) {
            if (size > LIMIT_AUDIO) return genericError;
        } else if (mimeType.equals("application/zip") || mimeType.equals("application/x-zip-compressed")) {
            if (size > LIMIT_ZIP) return genericError;
        } else if (mimeType.contains("pdf") || mimeType.contains("msword") || mimeType.contains("officedocument")) {
            if (size > LIMIT_DOC) return genericError;
        }
        return null;
    }
}