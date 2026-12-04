package com.sms.controller;

import com.sms.model.Student;
import com.sms.model.TestScore;
import com.sms.model.TimetableEntry;
import com.sms.repository.*;
import com.sms.service.StudentService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;

import java.security.Principal;
import java.time.LocalDate;
import java.util.List;

@Controller
@RequestMapping("/student")
public class StudentController {

    private final StudentRepository students;
    private final AttendanceRepository attendance;
    private final TestScoreRepository scores;
    private final TimetableRepository timetable;
    private final FeePaymentRepository payments;
    private final StudentService studentService;

    public StudentController(StudentRepository students, AttendanceRepository attendance,
                             TestScoreRepository scores, TimetableRepository timetable,
                             FeePaymentRepository payments, StudentService studentService) {
        this.students = students;
        this.attendance = attendance;
        this.scores = scores;
        this.timetable = timetable;
        this.payments = payments;
        this.studentService = studentService;
    }

    @ModelAttribute("me")
    public Student me(Principal p) {
        return students.findByUserUsername(p.getName())
                .orElseThrow(() -> new AccessDeniedException("No student profile for this login"));
    }

    private List<TimetableEntry> timetableOf(Student s) {
        return s.getBatch() == null ? List.of()
                : timetable.findByBatchOrderByDayOfWeekAscStartTimeAsc(s.getBatch());
    }

    @GetMapping
    public String dashboard(@ModelAttribute(name = "me", binding = false) Student me, Model model) {
        List<TestScore> results = scores.findByStudentOrderByTestDateDesc(me);
        var today = LocalDate.now().getDayOfWeek();
        model.addAttribute("att", studentService.attendanceSummary(me));
        model.addAttribute("fee", studentService.feeStatus(me));
        model.addAttribute("recentResults", results.stream().limit(5).toList());
        model.addAttribute("avgScore", results.stream().mapToDouble(TestScore::getPercentage).average().orElse(0));
        model.addAttribute("today", today);
        model.addAttribute("todayClasses",
                timetableOf(me).stream().filter(e -> e.getDayOfWeek() == today).toList());
        return "student/dashboard";
    }

    @GetMapping("/attendance")
    public String attendance(@ModelAttribute(name = "me", binding = false) Student me, Model model) {
        model.addAttribute("att", studentService.attendanceSummary(me));
        model.addAttribute("records", attendance.findByStudentOrderByDateDesc(me));
        return "student/attendance";
    }

    @GetMapping("/results")
    public String results(@ModelAttribute(name = "me", binding = false) Student me, Model model) {
        List<TestScore> list = scores.findByStudentOrderByTestDateDesc(me);
        model.addAttribute("results", list);
        model.addAttribute("avgScore", list.stream().mapToDouble(TestScore::getPercentage).average().orElse(0));
        return "student/results";
    }

    @GetMapping("/timetable")
    public String timetable(@ModelAttribute(name = "me", binding = false) Student me, Model model) {
        model.addAttribute("entries", timetableOf(me));
        return "student/timetable";
    }

    @GetMapping("/fees")
    public String fees(@ModelAttribute(name = "me", binding = false) Student me, Model model) {
        model.addAttribute("fee", studentService.feeStatus(me));
        model.addAttribute("payments", payments.findByStudentOrderByPaymentDateDesc(me));
        return "student/fees";
    }
}
