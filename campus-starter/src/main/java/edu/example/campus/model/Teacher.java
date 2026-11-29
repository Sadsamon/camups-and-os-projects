package edu.example.campus.model;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

/** Teacher profile; the login account is the linked AppUser. */
@Entity
@Table(name = "teachers", uniqueConstraints = {
    @UniqueConstraint(columnNames = "email"), @UniqueConstraint(columnNames = "user_id")})
public class Teacher {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 80)
    private String name;
    @Column(nullable = false, length = 120)
    private String email;
    @Column(nullable = false, length = 60)
    private String department;
    @OneToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private AppUser user;
    @OneToMany(mappedBy = "teacher")
    private List<Course> courses = new ArrayList<>();

    protected Teacher() { }
    public Teacher(String name, String email, String department, AppUser user) {
        this.name = name;
        this.email = email;
        this.department = department;
        this.user = user;
    }
    public Long getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getDepartment() { return department; }
    public AppUser getUser() { return user; }
}
