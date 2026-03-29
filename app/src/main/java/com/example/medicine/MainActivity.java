package com.example.medicine;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.splashscreen.SplashScreen;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Calendar;

public class MainActivity extends AppCompatActivity {

    RecyclerView weekCalendar;
    ImageButton btnPrev, btnNext;

    WeekAdapter adapter;
    Calendar currentWeek;

    FloatingActionButton addBtn;

    View dimBackground;
    LinearLayout fabMenu;

    boolean isFabOpen = false;

    // danh sách thuốc
    ArrayList<Medication> medList;

    RecyclerView medListView;
    TextView emptyText;

    MedicationAdapter medAdapter;

    private BroadcastReceiver uiUpdateReceiver;
    private Button btnTest;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        SplashScreen splashScreen = SplashScreen.installSplashScreen(this);

        final long startTime = System.currentTimeMillis();

        splashScreen.setKeepOnScreenCondition(() ->
                System.currentTimeMillis() - startTime < 3000
        );


        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        // Tạo notification channel trước
        createNotificationChannel();

        // Xin quyền notification Android 13+
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            if (ContextCompat.checkSelfPermission(this,
                    Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {

                ActivityCompat.requestPermissions(
                        this,
                        new String[]{Manifest.permission.POST_NOTIFICATIONS},
                        1001
                );
            }
        }

        // Khởi tạo views
        initViews();

        // Thiết lập calendar
        setupCalendar();

        // Thiết lập listeners
        setupListeners();

        // Thiết lập broadcast receiver
        setupBroadcastReceiver();

        // load thuốc
        loadMedication();

        // Window Insets
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        // Tìm nút dựa trên ID trong layout của bạn
        Button btnScan = findViewById(R.id.btnTracker);
        // Trong MainActivity.java, sửa lại đoạn xử lý nút bấm
        btnScan.setOnClickListener(v -> {
            if (checkSelfPermission(android.Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                // Nếu chưa có quyền, yêu cầu người dùng cấp quyền
                requestPermissions(new String[]{android.Manifest.permission.CAMERA}, 101);
            } else {
                // Nếu đã có quyền, mở màn hình quét
                Intent intent = new Intent(MainActivity.this, ScanMedicineActivity.class);
                startActivity(intent);
            }
        });

    }
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 101) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // Người dùng vừa bấm "Cho phép", tiến hành mở camera
                Intent intent = new Intent(MainActivity.this, ScanMedicineActivity.class);
                startActivity(intent);
            } else {
                Toast.makeText(this, "Bạn cần cấp quyền Camera để sử dụng tính năng này", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void initViews() {
        weekCalendar = findViewById(R.id.weekCalendar);
        btnPrev = findViewById(R.id.btnPrev);
        btnNext = findViewById(R.id.btnNext);
        medListView = findViewById(R.id.medList);
        emptyText = findViewById(R.id.emptyText);
        addBtn = findViewById(R.id.addBtn);
        dimBackground = findViewById(R.id.dimBackground);
        fabMenu = findViewById(R.id.fabMenu);
        btnTest = findViewById(R.id.btnTestNotification);

        medListView.setLayoutManager(new LinearLayoutManager(this));
        weekCalendar.setLayoutManager(new GridLayoutManager(this, 7));
    }

    private void setupCalendar() {
        // lấy ngày hôm nay
        currentWeek = Calendar.getInstance();

        int diff = currentWeek.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY;

        if (diff < 0) {
            diff += 7;
        }

        currentWeek.add(Calendar.DAY_OF_MONTH, -diff);

        adapter = new WeekAdapter(currentWeek);
        weekCalendar.setAdapter(adapter);

        Calendar today = Calendar.getInstance();
        int todayIndex = today.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY;

        if (todayIndex < 0) {
            todayIndex += 7;
        }

        weekCalendar.scrollToPosition(todayIndex);
    }

    private void setupListeners() {
        // tuần sau
        btnNext.setOnClickListener(v -> {
            currentWeek.add(Calendar.DAY_OF_MONTH, 7);
            adapter.updateWeek(currentWeek);
        });

        // tuần trước
        btnPrev.setOnClickListener(v -> {
            currentWeek.add(Calendar.DAY_OF_MONTH, -7);
            adapter.updateWeek(currentWeek);
        });

        // Nút test notification
        if (btnTest != null) {
            btnTest.setOnClickListener(v -> {
                if (medList != null && !medList.isEmpty()) {
                    // Test với thuốc đầu tiên trong danh sách
                    Medication testMed = medList.get(0);
                    Intent intent = new Intent(MainActivity.this, ReminderReceiver.class);
                    intent.putExtra("medicine_name", testMed.name);
                    intent.putExtra("medicine_time", testMed.time);
                    sendBroadcast(intent);
                    Toast.makeText(this, "Đã gửi notification test cho: " + testMed.name, Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, "Chưa có thuốc nào để test", Toast.LENGTH_SHORT).show();
                }
            });
        }

        // Floating button
        addBtn.setOnClickListener(v -> {
            if (!isFabOpen) {
                dimBackground.setVisibility(View.VISIBLE);
                fabMenu.setVisibility(View.VISIBLE);
                isFabOpen = true;
            } else {
                dimBackground.setVisibility(View.GONE);
                fabMenu.setVisibility(View.GONE);
                isFabOpen = false;
            }
        });

        dimBackground.setOnClickListener(v -> {
            dimBackground.setVisibility(View.GONE);
            fabMenu.setVisibility(View.GONE);
            isFabOpen = false;
        });

        // mở màn hình thêm thuốc
        findViewById(R.id.btnAddMedication).setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, AddMedicationActivity.class);
            startActivity(intent);
        });
    }

    private void setupBroadcastReceiver() {
        uiUpdateReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                Log.d("MainActivity", "========== BROADCAST RECEIVED ==========");
                Log.d("MainActivity", "Action: " + intent.getAction());

                // Load lại danh sách thuốc khi có broadcast
                runOnUiThread(() -> {
                    loadMedication();

                    // Force refresh adapter với delay nhỏ để đảm bảo dữ liệu đã được cập nhật
                    new Handler(Looper.getMainLooper()).postDelayed(() -> {
                        if (medAdapter != null) {
                            medAdapter.notifyDataSetChanged();
                            Log.d("MainActivity", "Adapter notified after delay");
                        }
                    }, 100);
                });

                Log.d("MainActivity", "========================================");
            }
        };

        // CÁCH 1: Chỉ dùng LocalBroadcastManager (an toàn nhất, không bị lỗi Android 14)
        LocalBroadcastManager.getInstance(this).registerReceiver(
                uiUpdateReceiver,
                new IntentFilter(ReminderReceiver.ACTION_UPDATE_UI)
        );

        // CÁCH 2: Nếu vẫn muốn dùng Broadcast thường, phải xử lý theo Android 14
        // Bỏ comment phần dưới nếu cần, nhưng khuyên dùng CÁCH 1
        /*
        IntentFilter filter = new IntentFilter(ReminderReceiver.ACTION_UPDATE_UI);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // Android 13+ (API 33+)
            registerReceiver(uiUpdateReceiver, filter, Context.RECEIVER_EXPORTED);
        } else {
            // Android dưới 13
            registerReceiver(uiUpdateReceiver, filter);
        }
        */

        Log.d("MainActivity", "Broadcast receiver registered");
    }

    /**
     * Tạo Notification Channel cho Android 8.0+
     */
    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    "medicine_channel",
                    "Medicine Reminder",
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Kênh thông báo nhắc uống thuốc");
            channel.enableVibration(true);

            NotificationManager manager = getSystemService(NotificationManager.class);
            manager.createNotificationChannel(channel);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadMedication();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (uiUpdateReceiver != null) {
            // Chỉ unregister LocalBroadcastManager
            LocalBroadcastManager.getInstance(this).unregisterReceiver(uiUpdateReceiver);

            // Bỏ comment nếu dùng CÁCH 2 ở trên
            /*
            try {
                unregisterReceiver(uiUpdateReceiver);
            } catch (Exception e) {
                // Receiver chưa được đăng ký hoặc đã được unregister
                Log.e("MainActivity", "Error unregistering receiver: " + e.getMessage());
            }
            */
        }
    }

    private void loadMedication() {

        SharedPreferences pref = getSharedPreferences("MED_DATA", MODE_PRIVATE);

        String json = pref.getString("med_list", null);

        Gson gson = new Gson();

        Type type = new TypeToken<ArrayList<Medication>>(){}.getType();

        medList = gson.fromJson(json, type);

        // LOG ĐỂ KIỂM TRA
        if (medList != null) {
            Log.d("MainActivity", "=== MEDICATION LIST ===");
            for (Medication m : medList) {
                Log.d("MainActivity", m.name + " - " + m.time + " - isNotified: " + m.isNotified);
            }
        }

        runOnUiThread(() -> {
            if (medList == null || medList.size() == 0) {
                emptyText.setVisibility(View.VISIBLE);
                medListView.setVisibility(View.GONE);
            } else {
                emptyText.setVisibility(View.GONE);
                medListView.setVisibility(View.VISIBLE);

                // Kiểm tra nếu adapter đã tồn tại thì cập nhật, không thì tạo mới
                if (medAdapter == null) {
                    medAdapter = new MedicationAdapter(this, medList);
                    medListView.setAdapter(medAdapter);
                } else {
                    medAdapter.updateList(medList);
                }
            }
        });
    }
}