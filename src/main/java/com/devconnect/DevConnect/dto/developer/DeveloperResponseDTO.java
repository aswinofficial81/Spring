package com.devconnect.DevConnect.dto.developer;

import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Skill;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

public class DeveloperResponseDTO {

    private Long id;
    private String name;
    private String email;
    private String phoneNumber;
    private String bio;
    private String city;
    private Double yearsOfExperience;
    private String githubUrl;
    private String linkedinUrl;
    private List<String> skills;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public DeveloperResponseDTO() {
    }

    public static DeveloperResponseDTO from(Developer developer) {
        DeveloperResponseDTO response = new DeveloperResponseDTO();
        response.id = developer.getDeveloperId();
        response.name = developer.getName();
        response.email = developer.getEmail();
        response.phoneNumber = developer.getPhoneNumber();
        response.bio = developer.getBio();
        response.city = developer.getCity();
        response.yearsOfExperience = developer.getYearsOfExperience();
        response.githubUrl = developer.getGithubInURL();
        response.linkedinUrl = developer.getLinkedInURL();

        if (developer.getSkills() != null) {
            response.skills = developer.getSkills()
                    .stream()
                    .map(Skill::getName)
                    .sorted()
                    .collect(Collectors.toList());
        } else {
            response.skills = List.of();
        }

        response.createdAt = developer.getCreatedAt();
        response.updatedAt = developer.getUpdatedAt();

        return response;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public String getBio() {
        return bio;
    }

    public String getCity() {
        return city;
    }

    public Double getYearsOfExperience() {
        return yearsOfExperience;
    }

    public String getGithubUrl() {
        return githubUrl;
    }

    public String getLinkedinUrl() {
        return linkedinUrl;
    }

    public List<String> getSkills() {
        return skills;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
