package com.sms.service;

import com.sms.model.*;
import com.sms.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class StudentService {

    private final StudentRepository students;
    private final AttendanceRepository attendance;
    private final TestScoreRepository scores;
    private final FeePaymentRepository payments;
    private final UserAccountService accounts;

    public StudentService(StudentRepository students, AttendanceRepository attendance,
                          TestScoreRepository scores, FeePaymentRepository payments,
                          UserAccountService accounts) {
        this.students = students;
        this.attendance = attendance;
        this.scores = scores;
        this.payments = payments;
        this.accounts = accounts;
    }

    @Transactional
    public Student create(Student form, Batch batch, String username, String password) {
        if (students.existsByRollNo(form.getRollNo()))
            throw new IllegalArgumentException("Roll number " + form.getRollNo() + " already exists");
        form.setId(null);
        form.setBatch(batch);
        if (form.getTotalFee() == 0 && batch != null) form.setTotalFee(batch.getCourse().getFee());
        form.setUser(accounts.newAccount(username, password, Role.STUDENT));
        return students.save(form);
    }

    @Transactional
    public Student update(Long id, Student form, Batch batch, String newPassword) {
        Student s = students.findById(id).orElseThrow();
        if (!s.getRollNo().equals(form.getRollNo()) && students.existsByRollNo(form.getRollNo()))
            throw new IllegalArgumentException("Roll number " + form.getRollNo() + " already exists");
        s.setRollNo(form.getRollNo());
        s.setName(form.getName());
        s.setEmail(form.getEmail());
        s.setPhone(form.getPhone());
        s.setDateOfBirth(form.getDateOfBirth());
        s.setGuardianName(form.getGuardianName());
        s.setAddress(form.getAddress());
        s.setTotalFee(form.getTotalFee());
        s.setBatch(batch);
        if (newPassword != null && !newPassword.isBlank()) accounts.changePassword(s.getUser(), newPassword);
        return students.save(s);
    }

    @Transactional
    public void delete(Long id) {
        Student s = students.findById(id).orElseThrow();
        attendance.deleteByStudent(s);
        scores.deleteByStudent(s);
        payments.deleteByStudent(s);
        students.delete(s);
    }

    public AttendanceSummary attendanceSummary(Student s) {
        return new AttendanceSummary(s, attendance.countByStudent(s), attendance.countByStudentAndPresentTrue(s));
    }

    public List<AttendanceSummary> attendanceSummaries(List<Student> list) {
        return list.stream().map(this::attendanceSummary).toList();
    }

    public FeeStatus feeStatus(Student s) {
        return new FeeStatus(s, s.getTotalFee(), payments.totalPaid(s));
    }
}
