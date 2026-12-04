package com.sms.repository;

import com.sms.model.Batch;
import com.sms.model.Student;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long> {
    Optional<Student> findByUserUsername(String username);
    List<Student> findByBatchOrderByRollNoAsc(Batch batch);
    List<Student> findByNameContainingIgnoreCaseOrRollNoContainingIgnoreCase(String name, String rollNo);
    boolean existsByRollNo(String rollNo);
    long countByBatch(Batch batch);
}
