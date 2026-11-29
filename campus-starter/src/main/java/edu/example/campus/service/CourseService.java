package edu.example.campus.service;

import edu.example.campus.model.AccountStatus;
import edu.example.campus.model.Course;
import edu.example.campus.model.Teacher;
import edu.example.campus.repository.AnnouncementRepository;
import edu.example.campus.repository.CourseRepository;
import edu.example.campus.repository.RegistrationRepository;
import edu.example.campus.repository.TeacherRepository;
import edu.example.campus.rest.ApiProblem;
import edu.example.campus.rules.InputRules;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.util.List;

/** A "course" is what the school calls a class. */
@RequestScoped
public class CourseService {
    @Inject private CourseRepository courses;
    @Inject private TeacherRepository teachers;
    @Inject private RegistrationRepository registrations;
    @Inject private AnnouncementRepository announcements;

    public record CoursePage(List<Course> items, long total, int page, int size) { }

    public CoursePage search(String rawKeyword, String rawPage, String rawSize) {
        String keyword = InputRules.keyword(rawKeyword);
        int page = InputRules.page(rawPage);
        int size = InputRules.size(rawSize);
        return new CoursePage(courses.list(keyword, InputRules.offset(page,size), size),
            courses.count(keyword), page, size);
    }

    public Course find(long id) { return courses.find(id); }
    public List<Course> listAll() { return courses.listAll(); }
    public long enrolled(long courseId) { return registrations.countByCourse(courseId); }

    public List<Course> forTeacher(String username) {
        Teacher teacher = teachers.findByUsername(username);
        return teacher == null ? List.of() : courses.listByTeacher(teacher.getId());
    }

    /** The course must exist and belong to this teacher, otherwise 404 or 403. */
    public Course requireOwned(long courseId, String teacherUsername) {
        Course course = courses.find(courseId);
        if (course == null) throw ApiProblem.notFound("COURSE_NOT_FOUND", "course does not exist");
        Teacher owner = course.getTeacher();
        if (owner == null || !owner.getUser().getUsername().equals(teacherUsername))
            throw ApiProblem.forbidden("NOT_YOUR_COURSE", "this course is not assigned to you");
        return course;
    }

    @Transactional
    public Course create(String rawCode, String rawTitle, Long teacherId) {
        String code = InputRules.courseCode(rawCode);
        String title = InputRules.required(rawTitle, "title", 100);
        if (courses.findByCode(code) != null)
            throw ApiProblem.conflict("COURSE_EXISTS", "course code already exists");
        Course course = new Course(code, title);
        course.assignTeacher(activeTeacher(teacherId));
        courses.save(course);
        courses.flush();
        return course;
    }

    @Transactional
    public Course update(long id, String rawCode, String rawTitle, Long teacherId) {
        Course course = courses.find(id);
        if (course == null) throw ApiProblem.notFound("COURSE_NOT_FOUND", "course does not exist");
        String code = InputRules.courseCode(rawCode);
        String title = InputRules.required(rawTitle, "title", 100);
        Course other = courses.findByCode(code);
        if (other != null && !other.getId().equals(id))
            throw ApiProblem.conflict("COURSE_EXISTS", "course code already exists");
        course.change(code, title);
        course.assignTeacher(activeTeacher(teacherId));
        return course;
    }

    /** A course with enrolled students cannot be deleted; its own announcements are removed with it. */
    @Transactional
    public void delete(long id) {
        Course course = courses.find(id);
        if (course == null) throw ApiProblem.notFound("COURSE_NOT_FOUND", "course does not exist");
        if (registrations.countByCourse(id) > 0)
            throw ApiProblem.conflict("HAS_REGISTRATIONS", "remove the enrollments of this course first");
        announcements.deleteByCourse(id);
        courses.delete(course);
    }

    /** null means "no teacher". Only an approved (ACTIVE) teacher can be assigned. */
    private Teacher activeTeacher(Long teacherId) {
        if (teacherId == null) return null;
        Teacher teacher = teachers.find(teacherId);
        if (teacher == null) throw ApiProblem.notFound("TEACHER_NOT_FOUND", "teacher does not exist");
        if (teacher.getUser().getStatus() != AccountStatus.ACTIVE)
            throw ApiProblem.conflict("TEACHER_NOT_ACTIVE", "only an approved teacher can be assigned");
        return teacher;
    }
}
