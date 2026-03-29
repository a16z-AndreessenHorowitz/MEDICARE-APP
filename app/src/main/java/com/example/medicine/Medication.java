package com.example.medicine;

public class Medication {

    public String name;
    public String frequency;
    public String time;
    public boolean isNotified;  // true = đã báo, false = chưa báo

    public Medication(String name, String frequency, String time) {
        this.name = name;
        this.frequency = frequency;
        this.time = time;
        this.isNotified = false;  // Mặc định chưa báo
    }
}