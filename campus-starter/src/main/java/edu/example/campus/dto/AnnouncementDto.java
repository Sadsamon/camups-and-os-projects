package edu.example.campus.dto;

import edu.example.campus.model.Announcement;

/** Public response data, independent of JPA entities. */
public class AnnouncementDto {
    private Long id;
    private String title;
    private String message;

    public AnnouncementDto() { }
    public AnnouncementDto(Long id, String title, String message) {
        this.id = id;
        this.title = title;
        this.message = message;
    }
    public Long getId() { return id; }
    public void setId(Long value) { this.id = value; }
    public String getTitle() { return title; }
    public void setTitle(String value) { this.title = value; }
    public String getMessage() { return message; }
    public void setMessage(String value) { this.message = value; }
    public static AnnouncementDto from(Announcement e) { return new AnnouncementDto(e.getId(), e.getTitle(), e.getMessage()); }
}
