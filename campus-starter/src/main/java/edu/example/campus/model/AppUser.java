package edu.example.campus.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** A login account. Passwords are never stored, only a salted PBKDF2 hash. */
@Entity
@Table(name = "users", uniqueConstraints = @UniqueConstraint(columnNames = "username"))
public class AppUser {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 30)
    private String username;
    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 12)
    private Role role;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 12)
    private AccountStatus status;
    @Column(name = "full_name", nullable = false, length = 80)
    private String fullName;
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    protected AppUser() { }
    public AppUser(String username, String passwordHash, Role role, AccountStatus status, String fullName) {
        this.username = username;
        this.passwordHash = passwordHash;
        this.role = role;
        this.status = status;
        this.fullName = fullName;
    }
    public Long getId() { return id; }
    public String getUsername() { return username; }
    public String getPasswordHash() { return passwordHash; }
    public Role getRole() { return role; }
    public AccountStatus getStatus() { return status; }
    public String getFullName() { return fullName; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void changePasswordHash(String hash) { this.passwordHash = hash; }
    public void changeStatus(AccountStatus status) { this.status = status; }
    public void changeFullName(String fullName) { this.fullName = fullName; }
}
