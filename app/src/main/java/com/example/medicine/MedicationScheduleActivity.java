package com.example.medicine;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class MedicationScheduleActivity extends AppCompatActivity {

    TextView medName;
    ListView frequencyList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_medication_schedule);

        medName = findViewById(R.id.medName);
        frequencyList = findViewById(R.id.frequencyList);

        // lấy tên thuốc từ màn hình trước
        String name = getIntent().getStringExtra("medicine_name");

        if (name != null) {
            medName.setText(name);
        }

        // Danh sách tần suất uống thuốc
        String[] options = {
                "Mỗi ngày",
                "Cách ngày",
                "Những ngày cụ thể trong tuần",
                "Theo chu kỳ lặp lại",
                "Mỗi X ngày",
                "Mỗi X tuần",
                "Mỗi X tháng",
                "Chỉ khi cần"
        };

        // Adapter cho ListView
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                R.layout.item_frequency,
                options
        );

        frequencyList.setAdapter(adapter);

        // khi chọn tần suất -> chuyển sang màn chọn giờ
        frequencyList.setOnItemClickListener((parent, view, position, id) -> {

            String selected = options[position];

            Intent intent = new Intent(
                    MedicationScheduleActivity.this,
                    TimePickerActivity.class
            );

            intent.putExtra("medicine_name", name);
            intent.putExtra("frequency", selected);

            startActivity(intent);
        });
    }
}