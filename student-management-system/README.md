# EduManage: Student Management System

Spring Boot 3 + Thymeleaf (HTML/CSS) + MySQL + Spring Security.

## Roles and features

| Role | Can do |
|------|--------|
| **Admin** | Manage **students**, **teachers**, **courses** and **batches** (create, edit, delete). Assign teachers to batches. Build each batch's **timetable**. Record **fee payments** and see fee status (Paid / Partial / Pending). Dashboard with totals. |
| **Teacher** | See assigned batches and weekly schedule. **Mark attendance** (per batch, per date; re-marking updates it). Attendance report with % per student. **Upload test scores** for a whole batch at once (auto % and grade). |
| **Student** | Dashboard with **attendance %**, average score, fee due and today's classes. Day-wise attendance, **results**, **timetable**, **fee status** with payment history. |

Every user can change their own password. Teachers can only work with batches the admin assigned to them.

## Requirements

* Java 17 or newer
* MySQL 8 (running on `localhost:3306`)
* Maven, or use the included wrapper (`mvnw.cmd` / `./mvnw`)

## Setup

1. Start MySQL. Open `src/main/resources/application.properties` and set
   `spring.datasource.username` / `spring.datasource.password` to your MySQL login.
   The database `student_mgmt` and all tables are **created automatically** on first run.
2. Run the app:
   ```
   mvnw.cmd spring-boot:run        (Windows)
   ./mvnw spring-boot:run          (Mac/Linux)
   ```
   Or open the folder in IntelliJ / Eclipse / VS Code and run `StudentManagementApplication`.
3. Open http://localhost:8080 and log in with the default admin:
   **username `admin`, password `admin123`** (change it under *Change Password*).

## First-time walkthrough

1. **Admin → Courses**: add a course (e.g. Java Full Stack, fee 30000).
2. **Admin → Teachers**: add a teacher and give them a username and password.
3. **Admin → Batches**: create a batch for the course and select the teacher(s).
4. **Admin → Students**: add students to the batch, each with a username and password.
   *Total fee* left at 0 uses the course fee.
5. **Admin → Timetable**: add classes (day, time, subject, teacher, room).
6. Log in as the **teacher**: mark attendance and upload test scores.
7. Log in as a **student**: see attendance %, results, timetable and fee status.
8. **Admin → Fees**: record payments; the student sees the updated status right away.

## Project structure

```
src/main/java/com/sms
├── StudentManagementApplication.java
├── config/       SecurityConfig (login and role rules), DbUserDetailsService, DataInitializer (default admin)
├── model/        JPA entities: AppUser, Role, Course, Batch, Teacher, Student,
│                 Attendance, TestScore, TimetableEntry, FeePayment
├── repository/   Spring Data JPA repositories
├── service/      StudentService, TeacherService, AttendanceService, UserAccountService,
│                 AttendanceSummary, FeeStatus
└── controller/   AuthController, AdminController (students and teachers),
                  AdminAcademicController (courses, batches, timetable), AdminFeeController,
                  TeacherController, StudentController
src/main/resources
├── application.properties
├── static/css/style.css
└── templates/    login, fragments (layout), admin/*, teacher/*, student/*
```

## Database tables (auto-created)

`users`, `courses`, `batches`, `batch_teachers`, `teachers`, `students`, `attendance`,
`test_scores`, `timetable`, `fee_payments`

## Tests

`mvnw.cmd test` runs an end-to-end test (`FullFlowTest`) of the whole admin → teacher → student flow
against an in-memory H2 database, so MySQL is not needed for tests.
