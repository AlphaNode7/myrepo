package com.sms.service;

import com.sms.model.Batch;
import com.sms.model.Role;
import com.sms.model.Teacher;
import com.sms.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TeacherService {

    private final TeacherRepository teachers;
    private final BatchRepository batches;
    private final TimetableRepository timetable;
    private final AttendanceRepository attendance;
    private final TestScoreRepository scores;
    private final UserAccountService accounts;

    public TeacherService(TeacherRepository teachers, BatchRepository batches, TimetableRepository timetable,
                          AttendanceRepository attendance, TestScoreRepository scores, UserAccountService accounts) {
        this.teachers = teachers;
        this.batches = batches;
        this.timetable = timetable;
        this.attendance = attendance;
        this.scores = scores;
        this.accounts = accounts;
    }

    @Transactional
    public Teacher create(Teacher form, String username, String password) {
        form.setId(null);
        form.setUser(accounts.newAccount(username, password, Role.TEACHER));
        return teachers.save(form);
    }

    @Transactional
    public Teacher update(Long id, Teacher form, String newPassword) {
        Teacher t = teachers.findById(id).orElseThrow();
        t.setName(form.getName());
        t.setEmail(form.getEmail());
        t.setPhone(form.getPhone());
        t.setSpecialization(form.getSpecialization());
        if (newPassword != null && !newPassword.isBlank()) accounts.changePassword(t.getUser(), newPassword);
        return teachers.save(t);
    }

    /** Removes the teacher but keeps attendance/score history (teacher reference is cleared). */
    @Transactional
    public void delete(Long id) {
        Teacher t = teachers.findById(id).orElseThrow();
        for (Batch b : batches.findByTeachersContainingOrderByNameAsc(t)) {
            b.getTeachers().remove(t);
            batches.save(b);
        }
        timetable.clearTeacher(t);
        attendance.clearTeacher(t);
        scores.clearTeacher(t);
        teachers.delete(t);
    }
}
