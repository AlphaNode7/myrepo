package com.sms.repository;

import com.sms.model.Attendance;
import com.sms.model.Batch;
import com.sms.model.Student;
import com.sms.model.Teacher;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {
    List<Attendance> findByStudentOrderByDateDesc(Student student);
    Optional<Attendance> findByStudentAndDate(Student student, LocalDate date);
    List<Attendance> findByStudentBatchAndDate(Batch batch, LocalDate date);
    long countByStudent(Student student);
    long countByStudentAndPresentTrue(Student student);
    void deleteByStudent(Student student);

    @Modifying
    @Query("update Attendance a set a.markedBy = null where a.markedBy = :teacher")
    void clearTeacher(Teacher teacher);
}
