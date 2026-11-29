package edu.example.campus.service;

import edu.example.campus.model.AccountStatus;
import edu.example.campus.model.AppUser;
import edu.example.campus.model.Role;
import edu.example.campus.model.Student;
import edu.example.campus.repository.RegistrationRepository;
import edu.example.campus.repository.StudentRepository;
import edu.example.campus.repository.UserRepository;
import edu.example.campus.rest.ApiProblem;
import edu.example.campus.rules.InputRules;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.util.List;
import java.util.Locale;

@RequestScoped
public class StudentService {
    @Inject private StudentRepository students;
    @Inject private RegistrationRepository registrations;
    @Inject private UserRepository users;
    @Inject private UserService accounts;

    public record StudentPage(List<Student> items, long total, int page, int size) { }

    public StudentPage search(String rawMajor, String rawPage, String rawSize) {
        String major = rawMajor == null || rawMajor.isBlank() ? "" : InputRules.major(rawMajor);
        int page = InputRules.page(rawPage);
        int size = InputRules.size(rawSize);
        int offset = InputRules.offset(page, size);
        return new StudentPage(students.list(major, offset, size), students.count(major), page, size);
    }

    /** Headmaster list: free-text search over name, major and email. */
    public StudentPage adminSearch(String rawText, String rawPage, String rawSize) {
        String text = InputRules.keyword(rawText);
        int page = InputRules.page(rawPage);
        int size = InputRules.size(rawSize);
        return new StudentPage(students.search(text, InputRules.offset(page, size), size),
            students.countSearch(text), page, size);
    }

    public Student find(long id) { return students.find(id); }
    public Student findByUsername(String username) { return students.findByUsername(username); }

    /** The headmaster creates the student record and the login account together. */
    @Transactional
    public Student create(String rawName, String rawEmail, String rawMajor, String rawUsername, String rawPassword) {
        String name = InputRules.required(rawName, "name", 80);
        String email = InputRules.email(rawEmail);
        String major = InputRules.major(rawMajor);
        if (students.findByEmail(email) != null)
            throw ApiProblem.conflict("EMAIL_EXISTS", "email is already registered");
        Student student = new Student(name, email, major);
        boolean wantsAccount = (rawUsername != null && !rawUsername.isBlank()) || (rawPassword != null && !rawPassword.isEmpty());
        if (wantsAccount) {
            AppUser user = accounts.create(rawUsername, rawPassword, name, Role.STUDENT, AccountStatus.ACTIVE);
            student.attachUser(user);
        }
        students.save(student);
        students.flush(); // Obtain generated identity; not a promise about future persistence.
        return student;
    }

    @Transactional
    public Student update(long id, String rawName, String rawEmail, String rawMajor) {
        Student student = students.find(id);
        if (student == null) throw ApiProblem.notFound("STUDENT_NOT_FOUND", "student does not exist");
        String name = InputRules.required(rawName, "name", 80);
        String email = InputRules.email(rawEmail);
        String major = InputRules.major(rawMajor);
        Student other = students.findByEmail(email);
        if (other != null && !other.getId().equals(id))
            throw ApiProblem.conflict("EMAIL_EXISTS", "email belongs to another student");
        student.changeProfile(name, email, major);
        if (student.getUser() != null) student.getUser().changeFullName(name);
        return student; // Managed JPA entity; modification flushed in transaction.
    }

    @Transactional
    public void delete(long id) {
        Student student = students.find(id);
        if (student == null) throw ApiProblem.notFound("STUDENT_NOT_FOUND", "student does not exist");
        if (registrations.countByStudent(id) > 0)
            throw ApiProblem.conflict("HAS_REGISTRATIONS", "remove registrations first");
        AppUser user = student.getUser();
        students.delete(student);
        students.flush();
        if (user != null) users.delete(user);
    }

    @Transactional
    public Student setStatus(long id, String rawStatus) {
        Student student = students.find(id);
        if (student == null) throw ApiProblem.notFound("STUDENT_NOT_FOUND", "student does not exist");
        if (student.getUser() == null) throw ApiProblem.conflict("NO_ACCOUNT", "this student has no login account");
        AccountStatus status = parseStatus(rawStatus, AccountStatus.ACTIVE, AccountStatus.DISABLED);
        student.getUser().changeStatus(status);
        return student;
    }

    @Transactional
    public void resetPassword(long id, String newPassword) {
        Student student = students.find(id);
        if (student == null) throw ApiProblem.notFound("STUDENT_NOT_FOUND", "student does not exist");
        if (student.getUser() == null) throw ApiProblem.conflict("NO_ACCOUNT", "this student has no login account");
        accounts.resetPassword(student.getUser(), newPassword);
    }

    static AccountStatus parseStatus(String raw, AccountStatus... allowed) {
        try {
            AccountStatus status = AccountStatus.valueOf(raw == null ? "" : raw.trim().toUpperCase(Locale.ROOT));
            for (AccountStatus a : allowed) if (a == status) return status;
        } catch (IllegalArgumentException ignored) { /* falls through to the error below */ }
        throw ApiProblem.badRequest("INVALID_STATUS", "status is not allowed here");
    }
}
