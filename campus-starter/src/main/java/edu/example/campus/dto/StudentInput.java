package edu.example.campus.dto;

import jakarta.validation.constraints.*;

/** Client input data, independent of JPA entities. */
public class StudentInput {
    @NotBlank @Size(max = 80)
    private String name;
    @NotBlank @Email @Size(max = 120)
    private String email;
    @NotBlank @Size(max = 40)
    private String major;

    /** Optional login account, created together with the student by the headmaster. */
    @Size(max = 30)
    private String username;
    @Size(max = 64)
    private String password;
    public StudentInput() { }
    public String getUsername() { return username; }
    public void setUsername(String value) { this.username = value; }
    public String getPassword() { return password; }
    public void setPassword(String value) { this.password = value; }
    public String getName() { return name; }
    public void setName(String value) { this.name = value; }
    public String getEmail() { return email; }
    public void setEmail(String value) { this.email = value; }
    public String getMajor() { return major; }
    public void setMajor(String value) { this.major = value; }
}
