package com.example.medicine;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.util.Log;
import android.speech.tts.TextToSpeech;
import androidx.core.app.NotificationCompat;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;
import java.util.Locale;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;

public class ReminderReceiver extends BroadcastReceiver {

    private static final String CHANNEL_ID = "medicine_channel";
    private static final String CHANNEL_NAME = "Nhắc uống thuốc";
    private static final String TAG = "ReminderReceiver";
    private static TextToSpeech tts;
    public static final String ACTION_UPDATE_UI = "com.example.medicine.UPDATE_UI";

    @Override
    public void onReceive(Context context, Intent intent) {
        String medName = intent.getStringExtra("medicine_name");
        String medTime = intent.getStringExtra("medicine_time");

        Log.d(TAG, "========== ALARM RECEIVED ==========");
        Log.d(TAG, "Medicine: " + medName);
        Log.d(TAG, "Time: " + medTime);

        // 1. CẬP NHẬT TRẠNG THÁI ĐÃ BÁO
        boolean updated = updateMedicationStatus(context, medName, medTime);
        Log.d(TAG, "Update status: " + (updated ? "SUCCESS" : "FAILED"));

        // 2. GỬI BROADCAST ĐỂ CẬP NHẬT UI - CHỈ DÙNG LocalBroadcastManager
        Intent updateIntent = new Intent(ACTION_UPDATE_UI);
        LocalBroadcastManager.getInstance(context).sendBroadcast(updateIntent);
        Log.d(TAG, "Broadcast sent");

        // 3. PHÁT GIỌNG NÓI THÔNG BÁO
        String speechText = "Đã đến giờ uống thuốc " + medName;
        playVoice(context, speechText);

        // 3. Tạo Notification Channel
        createNotificationChannel(context);

        // 4. Tạo Intent để mở app
        Intent openApp = new Intent(context, MainActivity.class);
        openApp.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);

        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                0,
                openApp,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        // 5. TẠO NOTIFICATION
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.medicine12)
                .setContentTitle("💊 NHẮC UỐNG THUỐC")
                .setContentText("Đã đến giờ uống: " + medName)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC);

        // 6. Gửi notification
        NotificationManager notificationManager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        notificationManager.notify((int) System.currentTimeMillis(), builder.build());

        Log.d(TAG, "Notification sent for: " + medName);
        Log.d(TAG, "====================================");
    }
    private void playVoice(Context context, String message) {
        tts = new TextToSpeech(context.getApplicationContext(), status -> {
            if (status == TextToSpeech.SUCCESS) {
                // 1. Thiết lập ngôn ngữ
                int result = tts.setLanguage(new Locale("vi", "VN"));

                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    Log.e(TAG, "Ngôn ngữ Tiếng Việt không hỗ trợ trên máy này");
                } else {

                    tts.setSpeechRate(0.8f);

                    tts.setPitch(0.6f);

                    // 4. Phát giọng nói
                    tts.speak(message, TextToSpeech.QUEUE_FLUSH, null, "MedicineTTS");
                }
            } else {
                Log.e(TAG, "Khởi tạo TTS thất bại");
            }
        });
    }
    private void showNotification(Context context, String medName) {
        createNotificationChannel(context);
        Intent openApp = new Intent(context, MainActivity.class);
        openApp.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);

        PendingIntent pendingIntent = PendingIntent.getActivity(
                context, 0, openApp,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.medicine12)
                .setContentTitle("💊 NHẮC UỐNG THUỐC")
                .setContentText("Đã đến giờ uống: " + medName)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC);

        NotificationManager notificationManager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        notificationManager.notify((int) System.currentTimeMillis(), builder.build());
    }
    private boolean updateMedicationStatus(Context context, String medName, String medTime) {
        try {
            SharedPreferences pref = context.getSharedPreferences("MED_DATA", Context.MODE_PRIVATE);
            String json = pref.getString("med_list", null);

            if (json == null) {
                Log.e(TAG, "med_list is NULL");
                return false;
            }

            Gson gson = new Gson();
            Type type = new TypeToken<ArrayList<Medication>>() {}.getType();
            ArrayList<Medication> list = gson.fromJson(json, type);

            if (list == null || list.isEmpty()) {
                Log.e(TAG, "list is NULL or EMPTY");
                return false;
            }

            boolean found = false;
            for (Medication med : list) {
                // So sánh cả tên và giờ cho chính xác
                if (med.name.equals(medName) && med.time.equals(medTime)) {
                    med.isNotified = true;
                    found = true;
                    Log.d(TAG, "Found and updated: " + med.name + " at " + med.time);
                    break;
                }
            }

            if (!found) {
                // Nếu không tìm thấy với cả giờ, thử chỉ tìm theo tên
                for (Medication med : list) {
                    if (med.name.equals(medName)) {
                        med.isNotified = true;
                        found = true;
                        Log.d(TAG, "Found by name only: " + med.name);
                        break;
                    }
                }
            }

            if (found) {
                SharedPreferences.Editor editor = pref.edit();
                editor.putString("med_list", gson.toJson(list));
                editor.apply();
                Log.d(TAG, "Saved to SharedPreferences");
                return true;
            } else {
                Log.e(TAG, "Medication not found: " + medName);
                return false;
            }

        } catch (Exception e) {
            Log.e(TAG, "Error updating status: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    private void createNotificationChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Kênh thông báo nhắc uống thuốc");
            channel.enableVibration(true);
            channel.setVibrationPattern(new long[]{0, 1000, 500, 1000});
            channel.setLockscreenVisibility(NotificationCompat.VISIBILITY_PUBLIC);

            NotificationManager manager = context.getSystemService(NotificationManager.class);
            manager.createNotificationChannel(channel);
        }
    }
}