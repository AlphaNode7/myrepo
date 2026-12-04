package com.sms.service;

import com.sms.model.Student;

public record AttendanceSummary(Student student, long totalClasses, long present) {
    public long absent() { return totalClasses - present; }
    public double percentage() {
        return totalClasses == 0 ? 0 : Math.round(present * 10000.0 / totalClasses) / 100.0;
    }
}
