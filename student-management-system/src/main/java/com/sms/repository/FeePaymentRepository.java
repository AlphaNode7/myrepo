package com.sms.repository;

import com.sms.model.FeePayment;
import com.sms.model.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface FeePaymentRepository extends JpaRepository<FeePayment, Long> {
    List<FeePayment> findByStudentOrderByPaymentDateDesc(Student student);
    void deleteByStudent(Student student);

    @Query("select coalesce(sum(f.amount), 0) from FeePayment f where f.student = :student")
    double totalPaid(Student student);

    @Query("select coalesce(sum(f.amount), 0) from FeePayment f")
    double totalCollected();
}
