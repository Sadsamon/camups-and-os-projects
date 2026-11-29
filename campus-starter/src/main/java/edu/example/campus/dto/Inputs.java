package edu.example.campus.dto;

/** Request bodies. Every value is validated again in InputRules on the server. */
public final class Inputs {
    private Inputs() { }

    public record Login(String username, String password) { }
    public record TeacherSignup(String fullName, String email, String username, String password, String department) { }
    public record PasswordChange(String currentPassword, String newPassword) { }
    public record PasswordReset(String newPassword) { }
    public record Status(String status) { }
    public record Grade(Integer grade) { }
    public record CourseUpdate(String code, String title, Long teacherId) { }
    public record Message(String title, String message) { }
}
