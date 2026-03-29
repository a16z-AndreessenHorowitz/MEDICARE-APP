package com.example.medicine;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class WeekAdapter extends RecyclerView.Adapter<WeekAdapter.ViewHolder> {

    Calendar weekStart;

    // Ép sang tiếng Việt
    SimpleDateFormat dayFormat = new SimpleDateFormat("EEE", new Locale("vi", "VN"));

    public WeekAdapter(Calendar date) {

        weekStart = (Calendar) date.clone();

        // Tính Monday của tuần hiện tại
        int diff = weekStart.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY;

        if (diff < 0) {
            diff += 7;
        }

        weekStart.add(Calendar.DAY_OF_MONTH, -diff);
    }

    public void updateWeek(Calendar date) {

        weekStart = (Calendar) date.clone();

        int diff = weekStart.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY;

        if (diff < 0) {
            diff += 7;
        }

        weekStart.add(Calendar.DAY_OF_MONTH, -diff);

        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {

        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_day, parent, false);

        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {

        Calendar date = (Calendar) weekStart.clone();

        // Lấy từng ngày trong tuần
        date.add(Calendar.DAY_OF_MONTH, position);

        String dayName = dayFormat.format(date.getTime());
        int dayNumber = date.get(Calendar.DAY_OF_MONTH);

        holder.dayName.setText(dayName);
        holder.dayNumber.setText(String.valueOf(dayNumber));

        Calendar today = Calendar.getInstance();

        // Highlight ngày hôm nay
        if (today.get(Calendar.DAY_OF_MONTH) == date.get(Calendar.DAY_OF_MONTH)
                && today.get(Calendar.MONTH) == date.get(Calendar.MONTH)
                && today.get(Calendar.YEAR) == date.get(Calendar.YEAR)) {

            holder.dayNumber.setBackgroundResource(R.drawable.day_circle_selected);
            holder.dayNumber.setTextColor(Color.WHITE);

        } else {

            holder.dayNumber.setBackgroundResource(R.drawable.day_circle);
            holder.dayNumber.setTextColor(Color.BLACK);
        }
    }

    @Override
    public int getItemCount() {

        return 7;
    }

    static class ViewHolder extends RecyclerView.ViewHolder {

        TextView dayName, dayNumber;

        ViewHolder(View itemView) {

            super(itemView);

            dayName = itemView.findViewById(R.id.dayName);
            dayNumber = itemView.findViewById(R.id.dayNumber);
        }
    }
}

