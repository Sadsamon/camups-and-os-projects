package edu.example.campus.model;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "students", uniqueConstraints = @UniqueConstraint(columnNames = "email"))
public class Student {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 80)
    private String name;
    @Column(nullable = false, length = 120)
    private String email;
    @Column(nullable = false, length = 40)
    private String major;
    /** Login account of this student; created by the headmaster. May be null for old records. */
    @OneToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "user_id", unique = true)
    private AppUser user;
    @OneToMany(mappedBy = "student")
    private List<Registration> registrations = new ArrayList<>();

    protected Student() { }
    public Student(String name, String email, String major) {
        this.name = name;
        this.email = email;
        this.major = major;
    }
    public Long getId() { return id; }
    public AppUser getUser() { return user; }
    public void attachUser(AppUser user) { this.user = user; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getMajor() { return major; }
    public void changeProfile(String name, String email, String major) {
        this.name = name;
        this.email = email;
        this.major = major;
    }
}
