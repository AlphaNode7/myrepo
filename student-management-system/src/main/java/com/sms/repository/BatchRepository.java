package com.sms.repository;

import com.sms.model.Batch;
import com.sms.model.Course;
import com.sms.model.Teacher;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BatchRepository extends JpaRepository<Batch, Long> {
    List<Batch> findByTeachersContainingOrderByNameAsc(Teacher teacher);
    long countByCourse(Course course);
}
