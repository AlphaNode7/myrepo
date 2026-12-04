package com.sms.repository;

import com.sms.model.Batch;
import com.sms.model.Student;
import com.sms.model.Teacher;
import com.sms.model.TestScore;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface TestScoreRepository extends JpaRepository<TestScore, Long> {
    List<TestScore> findByStudentOrderByTestDateDesc(Student student);
    List<TestScore> findByStudentBatchOrderByTestDateDescTestNameAscStudentRollNoAsc(Batch batch);
    void deleteByStudent(Student student);

    @Modifying
    @Query("update TestScore t set t.uploadedBy = null where t.uploadedBy = :teacher")
    void clearTeacher(Teacher teacher);
}
