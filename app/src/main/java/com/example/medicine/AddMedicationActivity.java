package com.example.medicine;

import android.content.Intent;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.InputStream;
import java.util.ArrayList;

import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;

public class AddMedicationActivity extends AppCompatActivity {

    AutoCompleteTextView searchMed;
    Button btnOk;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_medication);

        searchMed = findViewById(R.id.searchMed);
        btnOk = findViewById(R.id.btnOk);

        String scannedName = getIntent().getStringExtra("scanned_med_name");
        if (scannedName != null) {
            searchMed.setText(scannedName);
        }
        // load danh sách thuốc từ JSON
        ArrayList<String> medicines = loadMedicines();

        ArrayAdapter<String> adapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_dropdown_item_1line,
                        medicines
                );

        searchMed.setAdapter(adapter);
        searchMed.setThreshold(1);

        // khi bấm nút tiếp tục
        btnOk.setOnClickListener(v -> {

            String medicineName = searchMed.getText().toString();

            Intent intent = new Intent(
                    AddMedicationActivity.this,
                    MedicationScheduleActivity.class
            );

            intent.putExtra("medicine_name", medicineName);

            startActivity(intent);
        });
    }

    private ArrayList<String> loadMedicines() {

        ArrayList<String> list = new ArrayList<>();

        try {

            InputStream is = getAssets().open("medicines.json");

            int size = is.available();
            byte[] buffer = new byte[size];

            is.read(buffer);
            is.close();

            String json = new String(buffer, "UTF-8");

            JSONObject obj = new JSONObject(json);
            JSONArray arr = obj.getJSONArray("medicines");

            for (int i = 0; i < arr.length(); i++) {

                JSONObject item = arr.getJSONObject(i);
                list.add(item.getString("name"));

            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return list;
    }
}