package com.sms.repository;

import com.sms.model.Batch;
import com.sms.model.Teacher;
import com.sms.model.TimetableEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface TimetableRepository extends JpaRepository<TimetableEntry, Long> {
    List<TimetableEntry> findByBatchOrderByDayOfWeekAscStartTimeAsc(Batch batch);
    List<TimetableEntry> findByTeacherOrderByDayOfWeekAscStartTimeAsc(Teacher teacher);
    void deleteByBatch(Batch batch);

    @Modifying
    @Query("update TimetableEntry t set t.teacher = null where t.teacher = :teacher")
    void clearTeacher(Teacher teacher);
}
