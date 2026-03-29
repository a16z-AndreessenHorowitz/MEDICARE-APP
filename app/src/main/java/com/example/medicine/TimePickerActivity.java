package com.example.medicine;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.TextView;
import android.widget.TimePicker;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Calendar;

public class TimePickerActivity extends AppCompatActivity {

    TextView medName;
    TimePicker timePicker;
    Button btnNext;

    String name;
    String frequency;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_time_picker);

        medName = findViewById(R.id.medName);
        timePicker = findViewById(R.id.timePicker);
        btnNext = findViewById(R.id.btnNext);

        timePicker.setIs24HourView(true);

        name = getIntent().getStringExtra("medicine_name");
        frequency = getIntent().getStringExtra("frequency");

        if (name != null) {
            medName.setText(name);
        }

        btnNext.setOnClickListener(v -> {
            int hour = timePicker.getHour();
            int minute = timePicker.getMinute();

            String time = hour + ":" + minute;

            Medication med = new Medication(name, frequency, time);
            med.isNotified = false;  // Mặc định chưa báo
            saveMedication(med);

            // Đặt báo thức
            setReminder(name, hour, minute, time);

            Intent intent = new Intent(TimePickerActivity.this, MainActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
        });
    }

    private void saveMedication(Medication med) {
        SharedPreferences pref = getSharedPreferences("MED_DATA", MODE_PRIVATE);
        String json = pref.getString("med_list", null);

        Gson gson = new Gson();
        Type type = new TypeToken<ArrayList<Medication>>() {}.getType();

        ArrayList<Medication> list = gson.fromJson(json, type);

        if (list == null) {
            list = new ArrayList<>();
        }

        list.add(med);

        SharedPreferences.Editor editor = pref.edit();
        editor.putString("med_list", gson.toJson(list));
        editor.apply();

        Toast.makeText(this, "Đã thêm thuốc: " + med.name, Toast.LENGTH_SHORT).show();
    }

    private void setReminder(String medName, int hour, int minute, String time) {
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, hour);
        calendar.set(Calendar.MINUTE, minute);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);

        // Nếu giờ đã qua thì đặt cho ngày mai
        if (calendar.before(Calendar.getInstance())) {
            calendar.add(Calendar.DATE, 1);
        }

        AlarmManager alarmManager = (AlarmManager) getSystemService(ALARM_SERVICE);

        int requestCode = (medName + hour + minute).hashCode();

        Intent intent = new Intent(this, ReminderReceiver.class);
        intent.putExtra("medicine_name", medName);
        intent.putExtra("medicine_time", time);  // THÊM DÒNG NÀY - gửi cả giờ
        intent.setAction("ACTION_REMINDER_" + requestCode);

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                this,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        if (alarmManager != null) {
            // Kiểm tra quyền đặt báo thức chính xác
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (!alarmManager.canScheduleExactAlarms()) {
                    // Nếu chưa có quyền, yêu cầu cấp quyền
                    Intent permissionIntent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                    startActivity(permissionIntent);
                    Toast.makeText(this, "Vui lòng cấp quyền đặt báo thức chính xác", Toast.LENGTH_LONG).show();
                    return;
                }
            }

            // CÁCH 1: Dùng setAlarmClock (ưu tiên nhất)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                AlarmManager.AlarmClockInfo alarmClockInfo = new AlarmManager.AlarmClockInfo(
                        calendar.getTimeInMillis(),
                        pendingIntent
                );
                alarmManager.setAlarmClock(alarmClockInfo, pendingIntent);
                Toast.makeText(this, "Đã đặt báo thức lúc " + hour + ":" + minute, Toast.LENGTH_LONG).show();
            }
            // CÁCH 2: Fallback cho Android cũ
            else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), pendingIntent);
                Toast.makeText(this, "Đã đặt báo thức lúc " + hour + ":" + minute, Toast.LENGTH_LONG).show();
            }

            // Log để debug
            android.util.Log.d("AlarmSet", "Đặt báo thức cho " + medName + " lúc " + hour + ":" + minute);
        }
    }
}