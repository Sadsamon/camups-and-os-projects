package edu.example.campus.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** course == null means a school-wide announcement from the headmaster. */
@Entity
@Table(name = "announcements")
public class Announcement {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 100)
    private String title;
    @Column(nullable = false, length = 500)
    private String message;
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "course_id")
    private Course course;
    @Column(nullable = false, length = 80)
    private String author = "headmaster";
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    protected Announcement() { }
    public Announcement(String title, String message) {
        this.title = title;
        this.message = message;
    }
    public Announcement(String title, String message, Course course, String author) {
        this(title, message);
        this.course = course;
        this.author = author;
    }
    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getMessage() { return message; }
    public Course getCourse() { return course; }
    public String getAuthor() { return author; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
