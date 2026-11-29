package edu.example.campus.service;

import edu.example.campus.model.AccountStatus;
import edu.example.campus.model.AppUser;
import edu.example.campus.model.Role;
import edu.example.campus.model.Teacher;
import edu.example.campus.repository.AnnouncementRepository;
import edu.example.campus.repository.CourseRepository;
import edu.example.campus.repository.TeacherRepository;
import edu.example.campus.repository.UserRepository;
import edu.example.campus.rest.ApiProblem;
import edu.example.campus.rules.InputRules;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.util.List;

@RequestScoped
public class TeacherService {
    @Inject private TeacherRepository teachers;
    @Inject private CourseRepository courses;
    @Inject private AnnouncementRepository announcements;
    @Inject private UserRepository users;
    @Inject private UserService accounts;

    /** Public sign-up: the account exists but cannot sign in until the headmaster approves it. */
    @Transactional
    public Teacher signUp(String name, String email, String username, String password, String department) {
        return register(name, email, username, password, department, AccountStatus.PENDING);
    }

    /** Headmaster creates a teacher who can sign in at once. */
    @Transactional
    public Teacher createActive(String name, String email, String username, String password, String department) {
        return register(name, email, username, password, department, AccountStatus.ACTIVE);
    }

    private Teacher register(String rawName, String rawEmail, String rawUsername, String rawPassword,
                             String rawDepartment, AccountStatus status) {
        String name = InputRules.required(rawName, "name", 80);
        String email = InputRules.email(rawEmail);
        String department = InputRules.department(rawDepartment);
        if (teachers.findByEmail(email) != null)
            throw ApiProblem.conflict("EMAIL_EXISTS", "email is already registered");
        AppUser user = accounts.create(rawUsername, rawPassword, name, Role.TEACHER, status);
        Teacher teacher = new Teacher(name, email, department, user);
        teachers.save(teacher);
        teachers.flush();
        return teacher;
    }

    public List<Teacher> list(String rawStatus) {
        AccountStatus status = rawStatus == null || rawStatus.isBlank() ? null
            : StudentService.parseStatus(rawStatus, AccountStatus.values());
        return teachers.list(status);
    }

    public Teacher find(long id) { return teachers.find(id); }
    public Teacher findByUsername(String username) { return teachers.findByUsername(username); }

    /** Approve (ACTIVE), reject (REJECTED) or disable (DISABLED); other moves are refused. */
    @Transactional
    public Teacher setStatus(long id, String rawStatus) {
        Teacher teacher = teachers.find(id);
        if (teacher == null) throw ApiProblem.notFound("TEACHER_NOT_FOUND", "teacher does not exist");
        AccountStatus target = StudentService.parseStatus(rawStatus,
            AccountStatus.ACTIVE, AccountStatus.REJECTED, AccountStatus.DISABLED);
        AccountStatus current = teacher.getUser().getStatus();
        if (current == target) throw ApiProblem.conflict("NO_CHANGE", "the account already has that status");
        if (target == AccountStatus.REJECTED && current != AccountStatus.PENDING)
            throw ApiProblem.conflict("NOT_PENDING", "only a pending sign-up can be rejected");
        if (target == AccountStatus.DISABLED && current != AccountStatus.ACTIVE)
            throw ApiProblem.conflict("NOT_ACTIVE", "only an active account can be disabled");
        teacher.getUser().changeStatus(target);
        return teacher;
    }

    @Transactional
    public void resetPassword(long id, String newPassword) {
        Teacher teacher = teachers.find(id);
        if (teacher == null) throw ApiProblem.notFound("TEACHER_NOT_FOUND", "teacher does not exist");
        accounts.resetPassword(teacher.getUser(), newPassword);
    }

    /** Deleting a teacher keeps the courses; they simply have no teacher afterwards. */
    @Transactional
    public void delete(long id) {
        Teacher teacher = teachers.find(id);
        if (teacher == null) throw ApiProblem.notFound("TEACHER_NOT_FOUND", "teacher does not exist");
        AppUser user = teacher.getUser();
        courses.unassignTeacher(id);
        teachers.delete(teacher);
        teachers.flush();
        users.delete(user);
    }
}
