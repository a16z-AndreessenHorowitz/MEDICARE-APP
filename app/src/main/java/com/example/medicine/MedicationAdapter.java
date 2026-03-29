package com.example.medicine;

import android.content.Context;
import android.content.SharedPreferences;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.gson.Gson;

import java.util.ArrayList;

public class MedicationAdapter extends RecyclerView.Adapter<MedicationAdapter.ViewHolder> {

    private ArrayList<Medication> medList;
    private Context context;

    public MedicationAdapter(Context context, ArrayList<Medication> medList) {
        this.context = context;
        this.medList = medList;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context)
                .inflate(R.layout.item_medication, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Medication med = medList.get(position);

        holder.medName.setText(med.name);
        holder.medTime.setText(med.time);

        // Hiển thị trạng thái đã báo hay chưa
        if (med.isNotified) {
            holder.medStatus.setText("✅ Đã báo");
            holder.medStatus.setTextColor(context.getResources().getColor(android.R.color.holo_green_dark));
        } else {
            holder.medStatus.setText("⏳ Chờ báo");
            holder.medStatus.setTextColor(context.getResources().getColor(android.R.color.holo_orange_dark));
        }

        // Xử lý nút xóa (nếu cần)
        holder.deleteBtn.setOnClickListener(v -> {
            // Code xóa thuốc ở đây
            // Bạn có thể thêm dialog xác nhận trước khi xóa
            medList.remove(position);
            notifyItemRemoved(position);
            notifyItemRangeChanged(position, medList.size());

            // Lưu lại danh sách mới vào SharedPreferences
            saveMedicationList();
        });
    }

    @Override
    public int getItemCount() {
        return medList == null ? 0 : medList.size();
    }

    // Phương thức để cập nhật danh sách
    public void updateList(ArrayList<Medication> newList) {
        this.medList = newList;
        notifyDataSetChanged();
    }

    // Phương thức lưu danh sách vào SharedPreferences
    private void saveMedicationList() {
        SharedPreferences pref = context.getSharedPreferences("MED_DATA", Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = pref.edit();

        Gson gson = new Gson();
        String json = gson.toJson(medList);
        editor.putString("med_list", json);
        editor.apply();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView medIcon;
        TextView medName, medTime, medStatus;
        ImageButton deleteBtn;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            medIcon = itemView.findViewById(R.id.medIcon);
            medName = itemView.findViewById(R.id.medName);
            medTime = itemView.findViewById(R.id.medTime);
            medStatus = itemView.findViewById(R.id.medStatus);  // Đã có sẵn trong XML
            deleteBtn = itemView.findViewById(R.id.deleteBtn);
        }
    }
}