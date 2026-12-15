package com.devconnect.DevConnect.dto.developer;

import jakarta.validation.constraints.*;
import java.util.List;

public class CreateDeveloperRequestDTO {

    @NotBlank(message = "Name is required and must not be blank")
    @Size(min = 2, max = 100, message = "Name must be between 2 and 100 characters")
    private String name;

    @NotBlank(message = "Email is required and must not be blank")
    @Email(message = "Email must be a valid email address")
    private String email;

    @NotBlank(message = "Phone Number is required and must not be blank")
    @Pattern(
            regexp = "^\\+?[0-9\\-\\s]{7,20}$",
            message = "Phone number must be 7 to 20 characters containing digits, spaces, hyphens, or leading +"
    )
    private String phoneNumber;

    @Size(max = 2000, message = "Bio must not exceed 2000 characters")
    @NotBlank(message = "Bio is required and must not be blank")
    private String bio;

    @Size(max = 100, message = "City must not exceed 100 characters")
    private String city;

    @NotNull(message = "Years of experience is required")
    @Min(value = 0, message = "Years of experience cannot be negative")
    @Max(value = 60, message = "Years of experience cannot exceed 60")
    private Double yearsOfExperience;

    @Size(max = 255, message = "GitHub URL must not exceed 255 characters")
    private String gitHubUrl;

    @Size(max = 255, message = "LinkedIn URL must not exceed 255 characters")
    private String linkedInUrl;

    private List<String> skills;

    public CreateDeveloperRequestDTO() {
    }

    public CreateDeveloperRequestDTO(
            String name,
            String email,
            String phoneNumber,
            String bio,
            Double yearsOfExperience,
            String gitHubUrl,
            String linkedInUrl) {
        this.name = name;
        this.email = email;
        this.phoneNumber = phoneNumber;
        this.bio = bio;
        this.yearsOfExperience = yearsOfExperience;
        this.gitHubUrl = gitHubUrl;
        this.linkedInUrl = linkedInUrl;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public Double getYearsOfExperience() {
        return yearsOfExperience;
    }

    public void setYearsOfExperience(Double yearsOfExperience) {
        this.yearsOfExperience = yearsOfExperience;
    }

    public String getGitHubUrl() {
        return gitHubUrl;
    }

    public void setGitHubUrl(String gitHubUrl) {
        this.gitHubUrl = gitHubUrl;
    }

    public String getLinkedInUrl() {
        return linkedInUrl;
    }

    public void setLinkedInUrl(String linkedInUrl) {
        this.linkedInUrl = linkedInUrl;
    }

    public List<String> getSkills() {
        return skills;
    }

    public void setSkills(List<String> skills) {
        this.skills = skills;
    }
}
