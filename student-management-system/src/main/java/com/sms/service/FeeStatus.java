package com.sms.service;

import com.sms.model.Student;

public record FeeStatus(Student student, double totalFee, double paid) {
    public double due() { return Math.max(0, totalFee - paid); }
    public String status() {
        if (totalFee <= 0 || paid >= totalFee) return "PAID";
        return paid > 0 ? "PARTIAL" : "PENDING";
    }
}
