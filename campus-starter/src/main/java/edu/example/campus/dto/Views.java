package edu.example.campus.dto;

import edu.example.campus.model.Announcement;
import edu.example.campus.model.Course;
import edu.example.campus.model.Registration;
import edu.example.campus.model.Student;
import edu.example.campus.model.Teacher;

/** Response shapes for the dashboards. Passwords and hashes never appear here. */
public final class Views {
    private Views() { }

    public record Me(String username, String fullName, String role) { }

    public record StudentRow(Long id, String name, String email, String major, String username, String status) {
        public static StudentRow from(Student s) {
            var u = s.getUser();
            return new StudentRow(s.getId(), s.getName(), s.getEmail(), s.getMajor(),
                u == null ? null : u.getUsername(), u == null ? null : u.getStatus().name());
        }
    }

    public record TeacherRow(Long id, String name, String email, String department, String username, String status) {
        public static TeacherRow from(Teacher t) {
            return new TeacherRow(t.getId(), t.getName(), t.getEmail(), t.getDepartment(),
                t.getUser().getUsername(), t.getUser().getStatus().name());
        }
    }

    public record CourseRow(Long id, String code, String title, Long teacherId, String teacherName, long enrolled) {
        public static CourseRow from(Course c, long enrolled) {
            Teacher t = c.getTeacher();
            return new CourseRow(c.getId(), c.getCode(), c.getTitle(),
                t == null ? null : t.getId(), t == null ? null : t.getName(), enrolled);
        }
    }

    public record EnrollmentRow(Long id, Long studentId, String studentName, Long courseId, String courseCode,
                                String courseTitle, String teacherName, String semester, Integer grade) {
        public static EnrollmentRow from(Registration r) {
            Teacher t = r.getCourse().getTeacher();
            return new EnrollmentRow(r.getId(), r.getStudent().getId(), r.getStudent().getName(),
                r.getCourse().getId(), r.getCourse().getCode(), r.getCourse().getTitle(),
                t == null ? null : t.getName(), r.getSemester(), r.getGrade());
        }
    }

    public record AnnouncementRow(Long id, String title, String message, String course, String author, String createdAt) {
        public static AnnouncementRow from(Announcement a) {
            return new AnnouncementRow(a.getId(), a.getTitle(), a.getMessage(),
                a.getCourse() == null ? null : a.getCourse().getCode(), a.getAuthor(),
                a.getCreatedAt().toString());
        }
    }

    public record Overview(long students, long teachers, long pendingTeachers, long courses, long enrollments) { }
}
