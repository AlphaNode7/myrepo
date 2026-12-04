package com.sms.controller;

import com.sms.model.Batch;
import com.sms.model.Course;
import com.sms.model.TimetableEntry;
import com.sms.repository.*;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.List;
import java.util.stream.Collectors;

/** Admin: courses, batches and timetable. */
@Controller
@RequestMapping("/admin")
public class AdminAcademicController {

    private final CourseRepository courses;
    private final BatchRepository batches;
    private final TeacherRepository teachers;
    private final StudentRepository students;
    private final TimetableRepository timetable;

    public AdminAcademicController(CourseRepository courses, BatchRepository batches, TeacherRepository teachers,
                                   StudentRepository students, TimetableRepository timetable) {
        this.courses = courses;
        this.batches = batches;
        this.teachers = teachers;
        this.students = students;
        this.timetable = timetable;
    }

    @InitBinder("batch")
    void batchBinder(WebDataBinder binder) {
        binder.setDisallowedFields("id", "course", "course.*", "teachers", "teachers.*");
    }

    // ---------------------------------------------------------------- courses

    @GetMapping("/courses")
    public String courses(Model model) {
        model.addAttribute("courses", courses.findAll());
        return "admin/courses";
    }

    @GetMapping("/courses/new")
    public String newCourse(Model model) {
        model.addAttribute("course", new Course());
        return "admin/course-form";
    }

    @GetMapping("/courses/{id}/edit")
    public String editCourse(@PathVariable Long id, Model model) {
        model.addAttribute("course", courses.findById(id).orElseThrow());
        return "admin/course-form";
    }

    @PostMapping("/courses/save")
    public String saveCourse(@Valid @ModelAttribute("course") Course course, BindingResult result,
                             Model model, RedirectAttributes ra) {
        if (result.hasErrors()) return "admin/course-form";
        boolean codeTaken = courses.findAll().stream()
                .anyMatch(c -> c.getCode().equalsIgnoreCase(course.getCode()) && !c.getId().equals(course.getId()));
        if (codeTaken) {
            model.addAttribute("error", "Course code " + course.getCode() + " already exists");
            return "admin/course-form";
        }
        courses.save(course);
        ra.addFlashAttribute("success", "Course '" + course.getName() + "' saved");
        return "redirect:/admin/courses";
    }

    @PostMapping("/courses/{id}/delete")
    public String deleteCourse(@PathVariable Long id, RedirectAttributes ra) {
        Course c = courses.findById(id).orElseThrow();
        if (batches.countByCourse(c) > 0) {
            ra.addFlashAttribute("error", "Cannot delete: this course has batches. Delete its batches first.");
        } else {
            courses.delete(c);
            ra.addFlashAttribute("success", "Course deleted");
        }
        return "redirect:/admin/courses";
    }

    // ---------------------------------------------------------------- batches

    @GetMapping("/batches")
    public String batches(Model model) {
        List<Batch> list = batches.findAll();
        model.addAttribute("batches", list);
        model.addAttribute("studentCounts",
                list.stream().collect(Collectors.toMap(Batch::getId, students::countByBatch)));
        return "admin/batches";
    }

    @GetMapping("/batches/new")
    public String newBatch(Model model) {
        model.addAttribute("batch", new Batch());
        return batchForm(model);
    }

    @GetMapping("/batches/{id}/edit")
    public String editBatch(@PathVariable Long id, Model model) {
        model.addAttribute("batch", batches.findById(id).orElseThrow());
        return batchForm(model);
    }

    @PostMapping("/batches/save")
    public String saveBatch(@RequestParam(required = false) Long batchId,
                            @Valid @ModelAttribute("batch") Batch form, BindingResult result,
                            @RequestParam(required = false) Long courseId,
                            @RequestParam(required = false) List<Long> teacherIds,
                            Model model, RedirectAttributes ra) {
        form.setId(batchId);
        if (result.hasErrors()) return batchForm(model);
        if (courseId == null) {
            model.addAttribute("error", "Please select a course");
            return batchForm(model);
        }
        Batch b = batchId == null ? new Batch() : batches.findById(batchId).orElseThrow();
        b.setName(form.getName());
        b.setStartDate(form.getStartDate());
        b.setEndDate(form.getEndDate());
        b.setCourse(courses.findById(courseId).orElseThrow());
        b.setTeachers(new HashSet<>(teacherIds == null ? List.of() : teachers.findAllById(teacherIds)));
        try {
            batches.saveAndFlush(b);
        } catch (DataIntegrityViolationException e) {
            model.addAttribute("error", "A batch named '" + form.getName() + "' already exists");
            return batchForm(model);
        }
        ra.addFlashAttribute("success", "Batch '" + b.getName() + "' saved");
        return "redirect:/admin/batches";
    }

    @PostMapping("/batches/{id}/delete")
    @Transactional
    public String deleteBatch(@PathVariable Long id, RedirectAttributes ra) {
        Batch b = batches.findById(id).orElseThrow();
        if (students.countByBatch(b) > 0) {
            ra.addFlashAttribute("error", "Cannot delete: batch has students. Move or delete them first.");
        } else {
            timetable.deleteByBatch(b);
            batches.delete(b);
            ra.addFlashAttribute("success", "Batch deleted");
        }
        return "redirect:/admin/batches";
    }

    private String batchForm(Model model) {
        model.addAttribute("courses", courses.findAll());
        model.addAttribute("teachers", teachers.findAll());
        return "admin/batch-form";
    }

    // ---------------------------------------------------------------- timetable

    @GetMapping("/timetable")
    public String timetable(@RequestParam(required = false) Long batchId, Model model) {
        List<Batch> all = batches.findAll();
        model.addAttribute("batches", all);
        if (batchId == null && !all.isEmpty()) batchId = all.get(0).getId();
        if (batchId != null) {
            Batch b = batches.findById(batchId).orElseThrow();
            model.addAttribute("batch", b);
            model.addAttribute("entries", timetable.findByBatchOrderByDayOfWeekAscStartTimeAsc(b));
        }
        model.addAttribute("teachers", teachers.findAll());
        model.addAttribute("days", DayOfWeek.values());
        return "admin/timetable";
    }

    @PostMapping("/timetable/add")
    public String addTimetable(@RequestParam Long batchId, @RequestParam DayOfWeek dayOfWeek,
                               @RequestParam @DateTimeFormat(pattern = "HH:mm") LocalTime startTime,
                               @RequestParam @DateTimeFormat(pattern = "HH:mm") LocalTime endTime,
                               @RequestParam String subject,
                               @RequestParam(required = false) Long teacherId,
                               @RequestParam(required = false) String room,
                               RedirectAttributes ra) {
        if (!endTime.isAfter(startTime)) {
            ra.addFlashAttribute("error", "End time must be after start time");
        } else {
            TimetableEntry e = new TimetableEntry();
            e.setBatch(batches.findById(batchId).orElseThrow());
            e.setDayOfWeek(dayOfWeek);
            e.setStartTime(startTime);
            e.setEndTime(endTime);
            e.setSubject(subject);
            e.setRoom(room);
            if (teacherId != null) e.setTeacher(teachers.findById(teacherId).orElse(null));
            timetable.save(e);
            ra.addFlashAttribute("success", "Timetable slot added");
        }
        return "redirect:/admin/timetable?batchId=" + batchId;
    }

    @PostMapping("/timetable/{id}/delete")
    public String deleteTimetable(@PathVariable Long id, RedirectAttributes ra) {
        TimetableEntry e = timetable.findById(id).orElseThrow();
        Long batchId = e.getBatch().getId();
        timetable.delete(e);
        ra.addFlashAttribute("success", "Slot removed");
        return "redirect:/admin/timetable?batchId=" + batchId;
    }
}
