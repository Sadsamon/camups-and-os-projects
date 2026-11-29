package edu.example.campus.dto;

import jakarta.validation.constraints.*;

/** Client input data, independent of JPA entities. */
public class RegistrationInput {
    @NotNull @Min(1)
    private Long studentId;
    @NotNull @Min(1)
    private Long courseId;
    @NotBlank @Size(max = 24)
    private String semester;

    public RegistrationInput() { }
    public Long getStudentId() { return studentId; }
    public void setStudentId(Long value) { this.studentId = value; }
    public Long getCourseId() { return courseId; }
    public void setCourseId(Long value) { this.courseId = value; }
    public String getSemester() { return semester; }
    public void setSemester(String value) { this.semester = value; }
}
