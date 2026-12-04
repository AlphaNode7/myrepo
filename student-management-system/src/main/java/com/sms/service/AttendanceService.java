package com.sms.service;

import com.sms.model.*;
import com.sms.repository.AttendanceRepository;
import com.sms.repository.StudentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

@Service
public class AttendanceService {

    private final AttendanceRepository attendance;
    private final StudentRepository students;

    public AttendanceService(AttendanceRepository attendance, StudentRepository students) {
        this.attendance = attendance;
        this.students = students;
    }

    /** studentId -> present? for students of the batch already marked on that date. */
    public Map<Long, Boolean> existing(Batch batch, LocalDate date) {
        Map<Long, Boolean> map = new HashMap<>();
        for (Attendance a : attendance.findByStudentBatchAndDate(batch, date))
            map.put(a.getStudent().getId(), a.isPresent());
        return map;
    }

    /** Creates or updates attendance for every student in the batch for the given date. */
    @Transactional
    public int mark(Batch batch, LocalDate date, Collection<Long> presentIds, Teacher teacher) {
        Set<Long> present = presentIds == null ? Set.of() : new HashSet<>(presentIds);
        List<Student> list = students.findByBatchOrderByRollNoAsc(batch);
        for (Student s : list) {
            Attendance a = attendance.findByStudentAndDate(s, date).orElseGet(Attendance::new);
            a.setStudent(s);
            a.setDate(date);
            a.setPresent(present.contains(s.getId()));
            a.setMarkedBy(teacher);
            attendance.save(a);
        }
        return list.size();
    }
}
