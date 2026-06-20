package com.example.helegram;

import android.content.Context;
import com.cloudinary.android.MediaManager;
import java.util.HashMap;
import java.util.Map;

public class CloudinaryManager {

    public static void init(Context context) {
        Map<String, String> config = new HashMap<>();
        config.put("cloud_name", CloudinaryConfig.CLOUD_NAME);
        config.put("api_key", CloudinaryConfig.API_KEY);
        MediaManager.init(context, config);
    }
}