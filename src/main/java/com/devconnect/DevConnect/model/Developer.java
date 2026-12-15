package com.devconnect.DevConnect.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;


/**
 * Developer is a JPA entity mapped to the "developers" table.
 * Hibernate will create/manage this table based on our annotations.
 */
@Entity
@Table(name = "developers")
//@IdClass(DeveloperId.class)
public class Developer {

//    @EmbeddedId
//    private DeveloperId developerId;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "developer_id")
    private Long developerId;

    @Column(name = "name",
            nullable = false)
    private String name;

    @Column(name = "email",
            nullable = false,
            unique = true)
    private String email;

    @Column(name = "phone_number",
            nullable = false,
            unique = true)
    private String phoneNumber;

    @Column(name = "bio",
            nullable = false)
    private String bio;

    private String city;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "developer_skills", //Join Table Name
            joinColumns = @JoinColumn(name = "developer_id"), //FK pointing to this(Developer) entity
            inverseJoinColumns = @JoinColumn(name = "skill_id")
     )
    private List<Skill> skills = new ArrayList<>();

    @Column(name = "linkedin_url",
            unique = true)
    private String linkedInURL;

    @Column(name = "github_url",
            unique = true)
    private String githubInURL;

    @Column(name = "years_of_experience")
    private Double yearsOfExperience;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    // One to Many with projects
    @OneToMany(mappedBy = "owner", cascade = CascadeType.ALL)
    @JsonIgnore
    private List<Project> ownedProjects = new ArrayList<>();

    @OneToMany(mappedBy = "developer", cascade = CascadeType.ALL)
    private List<ProjectMember> enrolledProjects = new ArrayList<>();

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }


    public Developer() { // Required by JPA — must have no-arg constructor
    }

    public Developer(Long developerId, String name, String email) {
        this.developerId = developerId;
        this.name = name;
        this.email = email;
        this.skills = new ArrayList<>();
        createdAt = LocalDateTime.now();
    }

    public Developer(Long developerId, String name, String email, String phoneNumber) {
        this.developerId = developerId;
        this.name = name;
        this.email = email;
        this.skills = new ArrayList<>();
        this.phoneNumber = phoneNumber;
        createdAt = LocalDateTime.now();
    }

    // ─── Getters and Setters ─────────────────────────────────────
    public Long getDeveloperId() {
        return developerId;
    }

    public void setDeveloperId(Long developerId) {
        this.developerId = developerId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return this.email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
    }

    public List<Skill> getSkills() {
        return skills;
    }

    public void setSkills(List<Skill> skills) {
        if (this.skills == null) {
            this.skills = new ArrayList<>();
        } else {
            this.skills.clear();
        }
        if (skills != null) {
            this.skills.addAll(skills);
        }
    }

    public void addSkill(Skill skill) {
        if (skills == null) {
            skills = new ArrayList<>();
        }
        this.skills.add(skill);
    }

    public void addSkills(List<Skill> skills) {
        if (skills == null) {
            return;
        }
        if (this.skills == null) {
            this.skills = new ArrayList<>();
        }
        this.skills.addAll(skills);
    }

    public String getLinkedInURL() {
        return linkedInURL;
    }

    public void setLinkedInURL(String linkedInURL) {
        this.linkedInURL = linkedInURL;
    }

    public String getGithubInURL() {
        return githubInURL;
    }

    public void setGithubInURL(String githubInURL) {
        this.githubInURL = githubInURL;
    }

    public Double getYearsOfExperience() {
        return yearsOfExperience;
    }

    public void setYearsOfExperience(Double yearsOfExperience) {
        this.yearsOfExperience = yearsOfExperience;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public List<Project> getOwnedProjects() {
        return ownedProjects;
    }

    public void setOwnedProjects(List<Project> ownedProjects) {
        this.ownedProjects = ownedProjects;
    }

    public List<ProjectMember> getEnrolledProjects() {
        return enrolledProjects;
    }

    public void setEnrolledProjects(List<ProjectMember> enrolledProjects) {
        this.enrolledProjects = enrolledProjects;
    }
}
