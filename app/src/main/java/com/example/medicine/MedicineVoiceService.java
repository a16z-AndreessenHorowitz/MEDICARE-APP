package com.example.medicine;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;
import android.speech.tts.TextToSpeech;
import android.util.Log;
import java.util.Locale;

public class MedicineVoiceService extends Service {
    private TextToSpeech tts;
    private String message;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        message = intent.getStringExtra("speech_text");

        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                tts.setLanguage(new Locale("vi", "VN"));
                // Dùng UtteranceProgressListener để biết khi nào nói xong thì tắt Service
                tts.setOnUtteranceProgressListener(new android.speech.tts.UtteranceProgressListener() {
                    @Override
                    public void onStart(String utteranceId) {}
                    @Override
                    public void onDone(String utteranceId) {
                        stopSelf(); // Nói xong thì tự tắt service
                    }
                    @Override
                    public void onError(String utteranceId) {
                        stopSelf();
                    }
                });

                tts.speak(message, TextToSpeech.QUEUE_FLUSH, null, "MedicineTTS");
            }
        });

        return START_NOT_STICKY;
    }

    @Override
    public void onDestroy() {
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }
}