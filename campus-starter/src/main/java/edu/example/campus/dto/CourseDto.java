package edu.example.campus.dto;

import edu.example.campus.model.Course;

/** Public response data, independent of JPA entities. */
public class CourseDto {
    private Long id;
    private String code;
    private String title;

    public CourseDto() { }
    public CourseDto(Long id, String code, String title) {
        this.id = id;
        this.code = code;
        this.title = title;
    }
    public Long getId() { return id; }
    public void setId(Long value) { this.id = value; }
    public String getCode() { return code; }
    public void setCode(String value) { this.code = value; }
    public String getTitle() { return title; }
    public void setTitle(String value) { this.title = value; }
    public static CourseDto from(Course e) { return new CourseDto(e.getId(), e.getCode(), e.getTitle()); }
}
