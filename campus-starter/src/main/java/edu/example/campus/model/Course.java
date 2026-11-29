package edu.example.campus.model;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "courses", uniqueConstraints = @UniqueConstraint(columnNames = "code"))
public class Course {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 20)
    private String code;
    @Column(nullable = false, length = 100)
    private String title;
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "teacher_id")
    private Teacher teacher;
    @OneToMany(mappedBy = "course")
    private List<Registration> registrations = new ArrayList<>();

    protected Course() { }
    public Course(String code, String title) {
        this.code = code;
        this.title = title;
    }
    public Long getId() { return id; }
    public Teacher getTeacher() { return teacher; }
    public void assignTeacher(Teacher teacher) { this.teacher = teacher; }
    public void change(String code, String title) { this.code = code; this.title = title; }
    public String getCode() { return code; }
    public String getTitle() { return title; }
}
