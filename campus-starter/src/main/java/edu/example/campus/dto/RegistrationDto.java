package edu.example.campus.dto;

import edu.example.campus.model.Registration;

/** Public response data, independent of JPA entities. */
public class RegistrationDto {
    private Long id;
    private Long studentId;
    private Long courseId;
    private String semester;

    public RegistrationDto() { }
    public RegistrationDto(Long id, Long studentId, Long courseId, String semester) {
        this.id = id;
        this.studentId = studentId;
        this.courseId = courseId;
        this.semester = semester;
    }
    public Long getId() { return id; }
    public void setId(Long value) { this.id = value; }
    public Long getStudentId() { return studentId; }
    public void setStudentId(Long value) { this.studentId = value; }
    public Long getCourseId() { return courseId; }
    public void setCourseId(Long value) { this.courseId = value; }
    public String getSemester() { return semester; }
    public void setSemester(String value) { this.semester = value; }
    public static RegistrationDto from(Registration e) { return new RegistrationDto(e.getId(), e.getStudent().getId(), e.getCourse().getId(), e.getSemester()); }
}
