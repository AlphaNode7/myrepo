package com.sms.controller;

import com.sms.model.Batch;
import com.sms.model.Student;
import com.sms.model.Teacher;
import com.sms.model.TestScore;
import com.sms.repository.*;
import com.sms.service.AttendanceService;
import com.sms.service.StudentService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/teacher")
public class TeacherController {

    private final TeacherRepository teachers;
    private final BatchRepository batches;
    private final StudentRepository students;
    private final TestScoreRepository scores;
    private final TimetableRepository timetable;
    private final AttendanceService attendanceService;
    private final StudentService studentService;

    public TeacherController(TeacherRepository teachers, BatchRepository batches, StudentRepository students,
                             TestScoreRepository scores, TimetableRepository timetable,
                             AttendanceService attendanceService, StudentService studentService) {
        this.teachers = teachers;
        this.batches = batches;
        this.students = students;
        this.scores = scores;
        this.timetable = timetable;
        this.attendanceService = attendanceService;
        this.studentService = studentService;
    }

    @ModelAttribute("me")
    public Teacher me(Principal p) {
        return teachers.findByUserUsername(p.getName())
                .orElseThrow(() -> new AccessDeniedException("No teacher profile for this login"));
    }

    /** Teachers may only work with batches the admin assigned to them. */
    private Batch myBatch(Teacher t, Long batchId) {
        Batch b = batches.findById(batchId).orElseThrow();
        if (b.getTeachers().stream().noneMatch(x -> x.getId().equals(t.getId())))
            throw new AccessDeniedException("Batch not assigned to you");
        return b;
    }

    @GetMapping
    public String dashboard(@ModelAttribute(name = "me", binding = false) Teacher t, Model model) {
        List<Batch> mine = batches.findByTeachersContainingOrderByNameAsc(t);
        model.addAttribute("batches", mine);
        model.addAttribute("studentCounts",
                mine.stream().collect(Collectors.toMap(Batch::getId, students::countByBatch)));
        model.addAttribute("schedule", timetable.findByTeacherOrderByDayOfWeekAscStartTimeAsc(t));
        model.addAttribute("today", LocalDate.now().getDayOfWeek());
        return "teacher/dashboard";
    }

    // ---------------------------------------------------------------- attendance

    @GetMapping("/attendance")
    public String attendance(@ModelAttribute(name = "me", binding = false) Teacher t,
                             @RequestParam(required = false) Long batchId,
                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                             Model model) {
        model.addAttribute("batches", batches.findByTeachersContainingOrderByNameAsc(t));
        if (date == null) date = LocalDate.now();
        model.addAttribute("date", date);
        model.addAttribute("maxDate", LocalDate.now());
        if (batchId != null) {
            Batch b = myBatch(t, batchId);
            Map<Long, Boolean> existing = attendanceService.existing(b, date);
            model.addAttribute("batch", b);
            model.addAttribute("students", students.findByBatchOrderByRollNoAsc(b));
            model.addAttribute("existing", existing);
            model.addAttribute("alreadyMarked", !existing.isEmpty());
        }
        return "teacher/attendance";
    }

    @PostMapping("/attendance")
    public String saveAttendance(@ModelAttribute(name = "me", binding = false) Teacher t, @RequestParam Long batchId,
                                 @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                 @RequestParam(required = false) List<Long> presentIds,
                                 RedirectAttributes ra) {
        if (date.isAfter(LocalDate.now())) {
            ra.addFlashAttribute("error", "Cannot mark attendance for a future date");
        } else {
            int n = attendanceService.mark(myBatch(t, batchId), date, presentIds, t);
            ra.addFlashAttribute("success", "Attendance saved for " + n + " students on " + date);
        }
        return "redirect:/teacher/attendance?batchId=" + batchId + "&date=" + date;
    }

    @GetMapping("/attendance/report")
    public String attendanceReport(@ModelAttribute(name = "me", binding = false) Teacher t, @RequestParam Long batchId, Model model) {
        Batch b = myBatch(t, batchId);
        model.addAttribute("batch", b);
        model.addAttribute("rows", studentService.attendanceSummaries(students.findByBatchOrderByRollNoAsc(b)));
        return "teacher/attendance-report";
    }

    // ---------------------------------------------------------------- test scores

    @GetMapping("/scores")
    public String scores(@ModelAttribute(name = "me", binding = false) Teacher t,
                         @RequestParam(required = false) Long batchId, Model model) {
        model.addAttribute("batches", batches.findByTeachersContainingOrderByNameAsc(t));
        model.addAttribute("today", LocalDate.now());
        if (batchId != null) {
            Batch b = myBatch(t, batchId);
            model.addAttribute("batch", b);
            model.addAttribute("students", students.findByBatchOrderByRollNoAsc(b));
            model.addAttribute("scores", scores.findByStudentBatchOrderByTestDateDescTestNameAscStudentRollNoAsc(b));
        }
        return "teacher/scores";
    }

    @PostMapping("/scores")
    public String uploadScores(@ModelAttribute(name = "me", binding = false) Teacher t, @RequestParam Long batchId,
                               @RequestParam String testName, @RequestParam String subject,
                               @RequestParam double maxMarks,
                               @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate testDate,
                               @RequestParam Map<String, String> params,
                               RedirectAttributes ra) {
        Batch b = myBatch(t, batchId);
        String back = "redirect:/teacher/scores?batchId=" + batchId;
        if (maxMarks <= 0) {
            ra.addFlashAttribute("error", "Maximum marks must be greater than zero");
            return back;
        }
        // validate everything first so a bad entry doesn't leave a half-uploaded test
        List<Student> list = students.findByBatchOrderByRollNoAsc(b);
        Map<Student, Double> marks = new java.util.LinkedHashMap<>();
        for (Student s : list) {
            String v = params.get("marks_" + s.getId());
            if (v == null || v.isBlank()) continue; // blank = absent / not entered
            try {
                double m = Double.parseDouble(v.trim());
                if (m < 0 || m > maxMarks) throw new NumberFormatException();
                marks.put(s, m);
            } catch (NumberFormatException e) {
                ra.addFlashAttribute("error", "Marks for " + s.getName() + " must be a number between 0 and " + maxMarks);
                return back;
            }
        }
        marks.forEach((s, m) -> {
            TestScore ts = new TestScore();
            ts.setStudent(s);
            ts.setTestName(testName.trim());
            ts.setSubject(subject.trim());
            ts.setMaxMarks(maxMarks);
            ts.setMarksObtained(m);
            ts.setTestDate(testDate);
            ts.setUploadedBy(t);
            scores.save(ts);
        });
        ra.addFlashAttribute("success", "Uploaded '" + testName + "' scores for " + marks.size() + " students");
        return back;
    }

    @PostMapping("/scores/{id}/delete")
    public String deleteScore(@ModelAttribute(name = "me", binding = false) Teacher t, @PathVariable Long id, RedirectAttributes ra) {
        TestScore ts = scores.findById(id).orElseThrow();
        Long batchId = ts.getStudent().getBatch().getId();
        myBatch(t, batchId);
        scores.delete(ts);
        ra.addFlashAttribute("success", "Score deleted");
        return "redirect:/teacher/scores?batchId=" + batchId;
    }
}
