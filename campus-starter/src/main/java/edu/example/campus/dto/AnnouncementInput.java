package edu.example.campus.dto;

import jakarta.validation.constraints.*;

/** Client input data, independent of JPA entities. */
public class AnnouncementInput {
    @NotBlank @Size(max = 100)
    private String title;
    @NotBlank @Size(max = 500)
    private String message;

    public AnnouncementInput() { }
    public String getTitle() { return title; }
    public void setTitle(String value) { this.title = value; }
    public String getMessage() { return message; }
    public void setMessage(String value) { this.message = value; }
}
