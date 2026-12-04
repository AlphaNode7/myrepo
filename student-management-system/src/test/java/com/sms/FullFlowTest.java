package com.sms;

import com.sms.model.*;
import com.sms.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Drives the whole app: admin sets everything up, teacher marks attendance/scores, student views it. */
@SpringBootTest
@AutoConfigureMockMvc
class FullFlowTest {

    @Autowired MockMvc mvc;
    @Autowired CourseRepository courses;
    @Autowired BatchRepository batches;
    @Autowired TeacherRepository teachers;
    @Autowired StudentRepository students;
    @Autowired AttendanceRepository attendance;
    @Autowired TestScoreRepository scores;
    @Autowired AppUserRepository users;

    @Test
    void fullFlow() throws Exception {
        var admin = user("admin").roles("ADMIN");

        // ---- login with the seeded admin account
        mvc.perform(formLogin("/login").user("admin").password("admin123"))
           .andExpect(redirectedUrl("/admin"));
        mvc.perform(get("/login")).andExpect(status().isOk());

        // ---- admin pages render when empty
        for (String url : new String[]{"/admin", "/admin/students", "/admin/teachers", "/admin/courses",
                "/admin/batches", "/admin/timetable", "/admin/fees", "/admin/students/new",
                "/admin/teachers/new", "/admin/courses/new", "/admin/batches/new", "/account/password"})
            mvc.perform(get(url).with(admin)).andExpect(status().isOk());

        // ---- course
        mvc.perform(post("/admin/courses/save").with(admin).with(csrf())
                .param("code", "JFS").param("name", "Java Full Stack")
                .param("durationMonths", "6").param("fee", "30000"))
           .andExpect(redirectedUrl("/admin/courses"));
        Course course = courses.findAll().get(0);

        // ---- teacher (+ login account)
        mvc.perform(post("/admin/teachers/save").with(admin).with(csrf())
                .param("name", "Ravi Kumar").param("email", "ravi@example.com")
                .param("specialization", "Java").param("username", "ravi").param("password", "ravi123"))
           .andExpect(redirectedUrl("/admin/teachers"));
        Teacher teacher = teachers.findByUserUsername("ravi").orElseThrow();

        // ---- duplicate username is rejected and the form is shown again
        mvc.perform(post("/admin/teachers/save").with(admin).with(csrf())
                .param("name", "Other").param("username", "ravi").param("password", "xxxx"))
           .andExpect(status().isOk()).andExpect(model().attributeExists("error"));

        // ---- batch with assigned teacher
        mvc.perform(post("/admin/batches/save").with(admin).with(csrf())
                .param("name", "JFS-Morning").param("courseId", course.getId().toString())
                .param("startDate", "2026-01-05").param("teacherIds", teacher.getId().toString()))
           .andExpect(redirectedUrl("/admin/batches"));
        Batch batch = batches.findAll().get(0);
        assertThat(batch.getTeachers()).hasSize(1);

        // ---- students (+ login accounts); fee defaults to course fee
        for (int i = 1; i <= 2; i++) {
            mvc.perform(post("/admin/students/save").with(admin).with(csrf())
                    .param("rollNo", "R00" + i).param("name", "Student " + i)
                    .param("email", "s" + i + "@example.com").param("batchId", batch.getId().toString())
                    .param("totalFee", "0").param("username", "stu" + i).param("password", "pass" + i))
               .andExpect(redirectedUrl("/admin/students"));
        }
        Student s1 = students.findByUserUsername("stu1").orElseThrow();
        Student s2 = students.findByUserUsername("stu2").orElseThrow();
        assertThat(s1.getTotalFee()).isEqualTo(30000);

        // ---- edit student keeps login account
        mvc.perform(post("/admin/students/save").with(admin).with(csrf())
                .param("studentId", s1.getId().toString()).param("rollNo", "R001").param("name", "Asha Rao")
                .param("batchId", batch.getId().toString()).param("totalFee", "28000"))
           .andExpect(redirectedUrl("/admin/students"));
        s1 = students.findById(s1.getId()).orElseThrow();
        assertThat(s1.getName()).isEqualTo("Asha Rao");
        assertThat(s1.getUser().getUsername()).isEqualTo("stu1");

        // ---- timetable slot for today
        String today = LocalDate.now().getDayOfWeek().name();
        mvc.perform(post("/admin/timetable/add").with(admin).with(csrf())
                .param("batchId", batch.getId().toString()).param("dayOfWeek", today)
                .param("startTime", "09:00").param("endTime", "10:30").param("subject", "Spring Boot")
                .param("teacherId", teacher.getId().toString()).param("room", "Lab 1"))
           .andExpect(redirectedUrl("/admin/timetable?batchId=" + batch.getId()));

        // ---- fee payment
        mvc.perform(post("/admin/fees/" + s1.getId() + "/pay").with(admin).with(csrf())
                .param("amount", "10000").param("paymentDate", "2026-02-01").param("paymentMode", "UPI"))
           .andExpect(redirectedUrl("/admin/fees/" + s1.getId()));

        // ---- admin pages render with data
        for (String url : new String[]{"/admin", "/admin/students", "/admin/teachers", "/admin/courses",
                "/admin/batches", "/admin/timetable?batchId=" + batch.getId(), "/admin/fees",
                "/admin/fees?status=PARTIAL", "/admin/fees/" + s1.getId(), "/admin/students/" + s1.getId(),
                "/admin/students/" + s1.getId() + "/edit", "/admin/teachers/" + teacher.getId() + "/edit",
                "/admin/courses/" + course.getId() + "/edit", "/admin/batches/" + batch.getId() + "/edit"})
            mvc.perform(get(url).with(admin)).andExpect(status().isOk());

        // ---- teacher: login redirect, pages, attendance, scores
        mvc.perform(formLogin("/login").user("ravi").password("ravi123")).andExpect(redirectedUrl("/teacher"));
        var ravi = user("ravi").roles("TEACHER");
        mvc.perform(get("/teacher").with(ravi)).andExpect(status().isOk());
        mvc.perform(get("/teacher/attendance").with(ravi)).andExpect(status().isOk());
        mvc.perform(get("/teacher/attendance").param("batchId", batch.getId().toString()).with(ravi))
           .andExpect(status().isOk());

        mvc.perform(post("/teacher/attendance").with(ravi).with(csrf())
                .param("batchId", batch.getId().toString()).param("date", LocalDate.now().minusDays(1).toString())
                .param("presentIds", s1.getId().toString()))
           .andExpect(status().is3xxRedirection());
        mvc.perform(post("/teacher/attendance").with(ravi).with(csrf())
                .param("batchId", batch.getId().toString()).param("date", LocalDate.now().toString())
                .param("presentIds", s1.getId().toString(), s2.getId().toString()))
           .andExpect(status().is3xxRedirection());
        // re-marking the same day updates instead of duplicating
        mvc.perform(post("/teacher/attendance").with(ravi).with(csrf())
                .param("batchId", batch.getId().toString()).param("date", LocalDate.now().toString())
                .param("presentIds", s1.getId().toString()))
           .andExpect(status().is3xxRedirection());
        assertThat(attendance.countByStudent(s1)).isEqualTo(2);
        assertThat(attendance.countByStudentAndPresentTrue(s1)).isEqualTo(2);
        assertThat(attendance.countByStudentAndPresentTrue(s2)).isEqualTo(0);

        mvc.perform(get("/teacher/attendance").param("batchId", batch.getId().toString())
                .param("date", LocalDate.now().toString()).with(ravi)).andExpect(status().isOk());
        mvc.perform(get("/teacher/attendance/report").param("batchId", batch.getId().toString()).with(ravi))
           .andExpect(status().isOk());

        mvc.perform(post("/teacher/scores").with(ravi).with(csrf())
                .param("batchId", batch.getId().toString()).param("testName", "Unit Test 1")
                .param("subject", "Java").param("maxMarks", "50").param("testDate", "2026-02-10")
                .param("marks_" + s1.getId(), "45").param("marks_" + s2.getId(), "18"))
           .andExpect(status().is3xxRedirection());
        // out-of-range marks are rejected entirely
        mvc.perform(post("/teacher/scores").with(ravi).with(csrf())
                .param("batchId", batch.getId().toString()).param("testName", "Bad")
                .param("subject", "Java").param("maxMarks", "50").param("testDate", "2026-02-10")
                .param("marks_" + s1.getId(), "40").param("marks_" + s2.getId(), "99"))
           .andExpect(status().is3xxRedirection());
        assertThat(scores.findByStudentOrderByTestDateDesc(s1)).hasSize(1);
        mvc.perform(get("/teacher/scores").param("batchId", batch.getId().toString()).with(ravi))
           .andExpect(status().isOk());

        // ---- teacher cannot access a batch not assigned to them, nor admin pages
        mvc.perform(post("/admin/batches/save").with(admin).with(csrf())
                .param("name", "Other-Batch").param("courseId", course.getId().toString()))
           .andExpect(redirectedUrl("/admin/batches"));
        Batch other = batches.findAll().stream().filter(b -> b.getName().equals("Other-Batch")).findFirst().orElseThrow();
        mvc.perform(get("/teacher/attendance").param("batchId", other.getId().toString()).with(ravi))
           .andExpect(status().isForbidden());
        mvc.perform(get("/admin").with(ravi)).andExpect(status().isForbidden());

        // ---- student: all pages render with the right data
        mvc.perform(formLogin("/login").user("stu1").password("pass1")).andExpect(redirectedUrl("/student"));
        var stu = user("stu1").roles("STUDENT");
        mvc.perform(get("/student").with(stu)).andExpect(status().isOk())
           .andExpect(model().attribute("todayClasses", org.hamcrest.Matchers.hasSize(1)));
        mvc.perform(get("/student/attendance").with(stu)).andExpect(status().isOk())
           .andExpect(content().string(org.hamcrest.Matchers.containsString("100.0%")));
        mvc.perform(get("/student/results").with(stu)).andExpect(status().isOk())
           .andExpect(content().string(org.hamcrest.Matchers.containsString("Unit Test 1")));
        mvc.perform(get("/student/timetable").with(stu)).andExpect(status().isOk())
           .andExpect(content().string(org.hamcrest.Matchers.containsString("Spring Boot")));
        mvc.perform(get("/student/fees").with(stu)).andExpect(status().isOk())
           .andExpect(content().string(org.hamcrest.Matchers.containsString("PARTIAL")));
        mvc.perform(get("/teacher").with(stu)).andExpect(status().isForbidden());

        // ---- binding to the logged-in entity is disabled (no privilege escalation via request params)
        mvc.perform(get("/student").param("user.role", "ADMIN").param("totalFee", "0").with(stu))
           .andExpect(status().isOk());
        assertThat(users.findByUsername("stu1").orElseThrow().getRole()).isEqualTo(Role.STUDENT);
        assertThat(students.findByUserUsername("stu1").orElseThrow().getTotalFee()).isEqualTo(28000);

        // ---- change password
        mvc.perform(post("/account/password").with(stu).with(csrf())
                .param("currentPassword", "pass1").param("newPassword", "newpass")
                .param("confirmPassword", "newpass"))
           .andExpect(redirectedUrl("/account/password"));
        mvc.perform(formLogin("/login").user("stu1").password("newpass")).andExpect(redirectedUrl("/student"));

        // ---- deletes
        mvc.perform(post("/admin/teachers/" + teacher.getId() + "/delete").with(admin).with(csrf()))
           .andExpect(redirectedUrl("/admin/teachers"));
        mvc.perform(post("/admin/students/" + s2.getId() + "/delete").with(admin).with(csrf()))
           .andExpect(redirectedUrl("/admin/students"));
        assertThat(students.count()).isEqualTo(1);
        assertThat(users.existsByUsername("stu2")).isFalse();
        assertThat(users.existsByUsername("ravi")).isFalse();
        mvc.perform(get("/student/attendance").with(stu)).andExpect(status().isOk());
    }
}
