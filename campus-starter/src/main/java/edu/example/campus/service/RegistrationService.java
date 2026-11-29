package edu.example.campus.service;

import edu.example.campus.model.Course;
import edu.example.campus.model.Registration;
import edu.example.campus.model.Student;
import edu.example.campus.repository.CourseRepository;
import edu.example.campus.repository.RegistrationRepository;
import edu.example.campus.repository.StudentRepository;
import edu.example.campus.rest.ApiProblem;
import edu.example.campus.rules.InputRules;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.util.List;

@RequestScoped
public class RegistrationService {
    @Inject private StudentRepository students;
    @Inject private CourseRepository courses;
    @Inject private RegistrationRepository registrations;

    @Transactional
    public Registration enroll(long studentId, long courseId, String rawSemester) {
        String semester = InputRules.semester(rawSemester);
        Student student = students.find(studentId);
        Course course = courses.find(courseId);
        if (student == null || course == null)
            throw ApiProblem.notFound("REFERENCE_NOT_FOUND", "student or course does not exist");
        if (registrations.exists(studentId, courseId, semester))
            throw ApiProblem.conflict("ALREADY_REGISTERED", "student already enrolled in this semester");
        Registration registration = new Registration(student, course, semester);
        registrations.save(registration);
        registrations.flush();
        return registration;
    }

    public List<Registration> forStudent(long studentId) {
        if (students.find(studentId) == null)
            throw ApiProblem.notFound("STUDENT_NOT_FOUND", "student does not exist");
        return registrations.listByStudent(studentId);
    }

    public List<Registration> all() { return registrations.listAll(); }
    public List<Registration> forCourse(long courseId) { return registrations.listByCourse(courseId); }

    @Transactional
    public void unenroll(long id) {
        Registration registration = registrations.find(id);
        if (registration == null) throw ApiProblem.notFound("REGISTRATION_NOT_FOUND", "enrollment does not exist");
        registrations.delete(registration);
    }

    /** Only the teacher of the course may set a mark; the controller passes that teacher's username. */
    @Transactional
    public Registration grade(long id, Integer rawGrade, String teacherUsername) {
        Registration registration = registrations.find(id);
        if (registration == null) throw ApiProblem.notFound("REGISTRATION_NOT_FOUND", "enrollment does not exist");
        var owner = registration.getCourse().getTeacher();
        if (owner == null || !owner.getUser().getUsername().equals(teacherUsername))
            throw ApiProblem.forbidden("NOT_YOUR_COURSE", "this course is not assigned to you");
        registration.setGrade(InputRules.grade(rawGrade));
        return registration;
    }
}
