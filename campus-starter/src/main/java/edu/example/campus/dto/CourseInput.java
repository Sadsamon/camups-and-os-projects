package edu.example.campus.dto;

import jakarta.validation.constraints.*;

/** Client input data, independent of JPA entities. */
public class CourseInput {
    @NotBlank @Size(max = 20)
    private String code;
    @NotBlank @Size(max = 100)
    private String title;

    /** Optional: the approved teacher who teaches this course. */
    private Long teacherId;
    public CourseInput() { }
    public Long getTeacherId() { return teacherId; }
    public void setTeacherId(Long value) { this.teacherId = value; }
    public String getCode() { return code; }
    public void setCode(String value) { this.code = value; }
    public String getTitle() { return title; }
    public void setTitle(String value) { this.title = value; }
}
