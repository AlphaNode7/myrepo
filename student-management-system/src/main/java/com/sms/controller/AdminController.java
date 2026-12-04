package com.sms.controller;

import com.sms.model.Batch;
import com.sms.model.Student;
import com.sms.model.Teacher;
import com.sms.repository.*;
import com.sms.service.StudentService;
import com.sms.service.TeacherService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Admin dashboard + student and teacher management. */
@Controller
@RequestMapping("/admin")
public class AdminController {

    private final StudentRepository students;
    private final TeacherRepository teachers;
    private final CourseRepository courses;
    private final BatchRepository batches;
    private final FeePaymentRepository payments;
    private final StudentService studentService;
    private final TeacherService teacherService;

    public AdminController(StudentRepository students, TeacherRepository teachers, CourseRepository courses,
                           BatchRepository batches, FeePaymentRepository payments,
                           StudentService studentService, TeacherService teacherService) {
        this.students = students;
        this.teachers = teachers;
        this.courses = courses;
        this.batches = batches;
        this.payments = payments;
        this.studentService = studentService;
        this.teacherService = teacherService;
    }

    /** Never let a form set the id, login account or relations directly. */
    @InitBinder({"student", "teacher"})
    void initBinder(WebDataBinder binder) {
        binder.setDisallowedFields("id", "user", "user.*", "batch", "batch.*");
    }

    @GetMapping
    public String dashboard(Model model) {
        double collected = payments.totalCollected();
        double totalFees = students.findAll().stream().mapToDouble(Student::getTotalFee).sum();
        model.addAttribute("studentCount", students.count());
        model.addAttribute("teacherCount", teachers.count());
        model.addAttribute("courseCount", courses.count());
        model.addAttribute("batchCount", batches.count());
        model.addAttribute("feeCollected", collected);
        model.addAttribute("feePending", Math.max(0, totalFees - collected));
        return "admin/dashboard";
    }

    // ---------------------------------------------------------------- students

    @GetMapping("/students")
    public String students(@RequestParam(required = false) String q,
                           @RequestParam(required = false) Long batchId, Model model) {
        var list = (q != null && !q.isBlank())
                ? students.findByNameContainingIgnoreCaseOrRollNoContainingIgnoreCase(q, q)
                : batchId != null
                    ? students.findByBatchOrderByRollNoAsc(batches.findById(batchId).orElseThrow())
                    : students.findAll();
        model.addAttribute("students", list);
        model.addAttribute("batches", batches.findAll());
        model.addAttribute("q", q);
        model.addAttribute("batchId", batchId);
        return "admin/students";
    }

    @GetMapping("/students/new")
    public String newStudent(Model model) {
        model.addAttribute("student", new Student());
        return studentForm(model, null);
    }

    @GetMapping("/students/{id}/edit")
    public String editStudent(@PathVariable Long id, Model model) {
        Student s = students.findById(id).orElseThrow();
        model.addAttribute("student", s);
        return studentForm(model, s.getBatch() == null ? null : s.getBatch().getId());
    }

    @PostMapping("/students/save")
    public String saveStudent(@RequestParam(required = false) Long studentId,
                              @Valid @ModelAttribute("student") Student form, BindingResult result,
                              @RequestParam(required = false) Long batchId,
                              @RequestParam(required = false) String username,
                              @RequestParam(required = false) String password,
                              Model model, RedirectAttributes ra) {
        form.setId(studentId);
        if (result.hasErrors()) return studentForm(model, batchId);
        Batch batch = batchId == null ? null : batches.findById(batchId).orElse(null);
        try {
            if (studentId == null) studentService.create(form, batch, username, password);
            else studentService.update(studentId, form, batch, password);
            ra.addFlashAttribute("success", "Student '" + form.getName() + "' saved");
            return "redirect:/admin/students";
        } catch (IllegalArgumentException e) {
            form.setId(studentId);
            model.addAttribute("error", e.getMessage());
            return studentForm(model, batchId);
        }
    }

    @PostMapping("/students/{id}/delete")
    public String deleteStudent(@PathVariable Long id, RedirectAttributes ra) {
        studentService.delete(id);
        ra.addFlashAttribute("success", "Student deleted");
        return "redirect:/admin/students";
    }

    @GetMapping("/students/{id}")
    public String viewStudent(@PathVariable Long id, Model model) {
        Student s = students.findById(id).orElseThrow();
        model.addAttribute("student", s);
        model.addAttribute("att", studentService.attendanceSummary(s));
        model.addAttribute("fee", studentService.feeStatus(s));
        return "admin/student-view";
    }

    private String studentForm(Model model, Long batchId) {
        model.addAttribute("batches", batches.findAll());
        model.addAttribute("selectedBatchId", batchId);
        return "admin/student-form";
    }

    // ---------------------------------------------------------------- teachers

    @GetMapping("/teachers")
    public String teachers(Model model) {
        model.addAttribute("teachers", teachers.findAll());
        return "admin/teachers";
    }

    @GetMapping("/teachers/new")
    public String newTeacher(Model model) {
        model.addAttribute("teacher", new Teacher());
        return "admin/teacher-form";
    }

    @GetMapping("/teachers/{id}/edit")
    public String editTeacher(@PathVariable Long id, Model model) {
        model.addAttribute("teacher", teachers.findById(id).orElseThrow());
        return "admin/teacher-form";
    }

    @PostMapping("/teachers/save")
    public String saveTeacher(@RequestParam(required = false) Long teacherId,
                              @Valid @ModelAttribute("teacher") Teacher form, BindingResult result,
                              @RequestParam(required = false) String username,
                              @RequestParam(required = false) String password,
                              Model model, RedirectAttributes ra) {
        form.setId(teacherId);
        if (result.hasErrors()) return "admin/teacher-form";
        try {
            if (teacherId == null) teacherService.create(form, username, password);
            else teacherService.update(teacherId, form, password);
            ra.addFlashAttribute("success", "Teacher '" + form.getName() + "' saved");
            return "redirect:/admin/teachers";
        } catch (IllegalArgumentException e) {
            form.setId(teacherId);
            model.addAttribute("error", e.getMessage());
            return "admin/teacher-form";
        }
    }

    @PostMapping("/teachers/{id}/delete")
    public String deleteTeacher(@PathVariable Long id, RedirectAttributes ra) {
        teacherService.delete(id);
        ra.addFlashAttribute("success", "Teacher deleted");
        return "redirect:/admin/teachers";
    }
}
