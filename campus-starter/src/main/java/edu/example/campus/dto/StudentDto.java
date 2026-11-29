package edu.example.campus.dto;

import edu.example.campus.model.Student;

/** Public response data, independent of JPA entities. */
public class StudentDto {
    private Long id;
    private String name;
    private String major;

    public StudentDto() { }
    public StudentDto(Long id, String name, String major) {
        this.id = id;
        this.name = name;
        this.major = major;
    }
    public Long getId() { return id; }
    public void setId(Long value) { this.id = value; }
    public String getName() { return name; }
    public void setName(String value) { this.name = value; }
    public String getMajor() { return major; }
    public void setMajor(String value) { this.major = value; }
    public static StudentDto from(Student e) { return new StudentDto(e.getId(), e.getName(), e.getMajor()); }
}
