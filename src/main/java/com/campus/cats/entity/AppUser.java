package com.campus.cats.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "app_users")
public class AppUser {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 32)
    private String username;
    @Column(nullable = false, length = 100)
    private String passwordHash;
    @Column(nullable = false, length = 16)
    private String role;

    @Column(length = 500)
    private String avatarUrl;

    @Column(length = 200)
    private String bio;

    private LocalDate birthday;

    @Column(name = "joined_at")
    private LocalDate joinedAt;

    @Column(name = "last_login_date")
    private LocalDate lastLoginDate;

    @Column(name = "login_days")
    private Integer loginDays = 0;

    @Column(name = "last_welcome", length = 500)
    private String lastWelcome;

    public AppUser() {}

    public AppUser(String username, String passwordHash, String role) {
        this.username = username;
        this.passwordHash = passwordHash;
        this.role = role;
    }

    @PrePersist
    protected void onCreate() {
        if (joinedAt == null) joinedAt = LocalDate.now();
        if (loginDays == null) loginDays = 0;
    }

    public Long getId() { return id; }
    public String getUsername() { return username; }
    public String getPasswordHash() { return passwordHash; }
    public String getRole() { return role; }
    public String getAvatarUrl() { return avatarUrl; }
    public void setAvatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; }
    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }
    public LocalDate getBirthday() { return birthday; }
    public void setBirthday(LocalDate birthday) { this.birthday = birthday; }
    public LocalDate getJoinedAt() { return joinedAt; }
    public void setJoinedAt(LocalDate joinedAt) { this.joinedAt = joinedAt; }
    public LocalDate getLastLoginDate() { return lastLoginDate; }
    public void setLastLoginDate(LocalDate lastLoginDate) { this.lastLoginDate = lastLoginDate; }
    public Integer getLoginDays() { return loginDays; }
    public void setLoginDays(Integer loginDays) { this.loginDays = loginDays; }
    public String getLastWelcome() { return lastWelcome; }
    public void setLastWelcome(String lastWelcome) { this.lastWelcome = lastWelcome; }
}
