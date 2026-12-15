package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.MemberRole;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectMember;
import com.devconnect.DevConnect.model.ProjectStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Response DTO for Project, representing owner and members as bounded summaries
 * to avoid exposing JPA entities or causing recursive JSON serialization.
 */
public class ProjectResponseDTO {

    private Long id;
    private String title;
    private String description;
    private ProjectStatus status;
    private OwnerSummaryDTO owner;
    private List<ProjectMemberSummaryDTO> members;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public ProjectResponseDTO() {
    }

    public static ProjectResponseDTO from(Project project) {
        ProjectResponseDTO response = new ProjectResponseDTO();
        response.id = project.getProjectId();
        response.title = project.getTitle();
        response.description = project.getDescription();
        response.status = project.getStatus();

        if (project.getOwner() != null) {
            response.owner = OwnerSummaryDTO.from(project.getOwner());
        }

        if (project.getMembers() != null) {
            response.members = project.getMembers()
                    .stream()
                    .map(ProjectMemberSummaryDTO::from)
                    .collect(Collectors.toList());
        } else {
            response.members = List.of();
        }

        response.createdAt = project.getCreatedAt();
        response.updatedAt = project.getUpdatedAt();
        return response;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public ProjectStatus getStatus() {
        return status;
    }

    public OwnerSummaryDTO getOwner() {
        return owner;
    }

    public List<ProjectMemberSummaryDTO> getMembers() {
        return members;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public static class OwnerSummaryDTO {
        private Long id;
        private String name;
        private String email;

        public OwnerSummaryDTO() {
        }

        public static OwnerSummaryDTO from(Developer developer) {
            OwnerSummaryDTO dto = new OwnerSummaryDTO();
            dto.id = developer.getDeveloperId();
            dto.name = developer.getName();
            dto.email = developer.getEmail();
            return dto;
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
    }

    public static class ProjectMemberSummaryDTO {
        private Long developerId;
        private String developerName;
        private MemberRole role;
        private LocalDateTime joinedAt;

        public ProjectMemberSummaryDTO() {
        }

        public static ProjectMemberSummaryDTO from(ProjectMember member) {
            ProjectMemberSummaryDTO dto = new ProjectMemberSummaryDTO();
            if (member.getDeveloper() != null) {
                dto.developerId = member.getDeveloper().getDeveloperId();
                dto.developerName = member.getDeveloper().getName();
            }
            dto.role = member.getMemberRole();
            dto.joinedAt = member.getJoinedAt();
            return dto;
        }

        public Long getDeveloperId() {
            return developerId;
        }

        public String getDeveloperName() {
            return developerName;
        }

        public MemberRole getRole() {
            return role;
        }

        public LocalDateTime getJoinedAt() {
            return joinedAt;
        }
    }
}

