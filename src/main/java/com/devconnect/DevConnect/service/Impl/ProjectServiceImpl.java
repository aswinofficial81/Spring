package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.project.CreateProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.PatchProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectMemberRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectResponseDTO;
import com.devconnect.DevConnect.dto.project.UpdateProjectRequestDTO;
import com.devconnect.DevConnect.exception.ConflictException;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.MemberRole;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectMember;
import com.devconnect.DevConnect.model.ProjectStatus;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectMemberRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.service.ProjectService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ProjectServiceImpl implements ProjectService {

    private final ProjectRepository projectRepository;
    private final DeveloperRepository developerRepository;
    private final ProjectMemberRepository projectMemberRepository;

    public ProjectServiceImpl(
            ProjectRepository projectRepository,
            DeveloperRepository developerRepository,
            ProjectMemberRepository projectMemberRepository) {
        this.projectRepository = projectRepository;
        this.developerRepository = developerRepository;
        this.projectMemberRepository = projectMemberRepository;
    }

    @Override
    @Transactional
    public ProjectResponseDTO createProject(CreateProjectRequestDTO requestDTO) {
        Developer owner = resolveDeveloper(requestDTO.getOwnerId());
        String trimmedTitle = requestDTO.getTitle().trim();

        if (projectRepository.existsByTitleIgnoreCaseAndOwnerDeveloperId(trimmedTitle, owner.getDeveloperId())) {
            throw new ConflictException("Owner already has a project with title: " + trimmedTitle);
        }

        Project project = new Project();
        project.setTitle(trimmedTitle);
        project.setDescription(requestDTO.getDescription());
        project.setStatus(requestDTO.getStatus() != null ? requestDTO.getStatus() : ProjectStatus.OPEN);
        project.setOwner(owner);

        if (requestDTO.getMembers() != null) {
            reconcileMembers(project, requestDTO.getMembers());
        }

        Project saved = projectRepository.save(project);
        return ProjectResponseDTO.from(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getAllProjects() {
        return projectRepository.findAll()
                .stream()
                .map(ProjectResponseDTO::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public ProjectResponseDTO getProjectById(Long projectId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + projectId));
        return ProjectResponseDTO.from(project);
    }

    @Override
    @Transactional
    public ProjectResponseDTO replaceProject(Long projectId, UpdateProjectRequestDTO requestDTO) {
        Project existing = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + projectId));

        Developer owner = resolveDeveloper(requestDTO.getOwnerId());
        String trimmedTitle = requestDTO.getTitle().trim();

        if (projectRepository.existsByTitleIgnoreCaseAndOwnerDeveloperIdAndProjectIdNot(
                trimmedTitle, owner.getDeveloperId(), projectId)) {
            throw new ConflictException("Owner already has another project with title: " + trimmedTitle);
        }

        existing.setTitle(trimmedTitle);
        existing.setDescription(requestDTO.getDescription());
        existing.setStatus(requestDTO.getStatus());
        existing.setOwner(owner);

        if (requestDTO.getMembers() != null) {
            reconcileMembers(existing, requestDTO.getMembers());
        }

        Project saved = projectRepository.save(existing);
        return ProjectResponseDTO.from(saved);
    }

    @Override
    @Transactional
    public ProjectResponseDTO updateProject(Long projectId, PatchProjectRequestDTO requestDTO) {
        Project existing = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + projectId));

        Developer targetOwner = requestDTO.getOwnerId() != null
                ? resolveDeveloper(requestDTO.getOwnerId())
                : existing.getOwner();

        String targetTitle = isNonBlank(requestDTO.getTitle())
                ? requestDTO.getTitle().trim()
                : existing.getTitle();

        if (projectRepository.existsByTitleIgnoreCaseAndOwnerDeveloperIdAndProjectIdNot(
                targetTitle, targetOwner.getDeveloperId(), projectId)) {
            throw new ConflictException("Owner already has another project with title: " + targetTitle);
        }

        if (isNonBlank(requestDTO.getTitle())) {
            existing.setTitle(targetTitle);
        }
        if (isNonBlank(requestDTO.getDescription())) {
            existing.setDescription(requestDTO.getDescription().trim());
        }
        if (requestDTO.getStatus() != null) {
            existing.setStatus(requestDTO.getStatus());
        }
        if (requestDTO.getOwnerId() != null) {
            existing.setOwner(targetOwner);
        }
        if (requestDTO.getMembers() != null) {
            reconcileMembers(existing, requestDTO.getMembers());
        }

        Project saved = projectRepository.save(existing);
        return ProjectResponseDTO.from(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getProjectsBySkill(String skill) {
        if (skill == null || skill.isBlank()) {
            return List.of();
        }
        return projectRepository.findProjectsBySkill(skill.trim())
                .stream()
                .map(ProjectResponseDTO::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getProjectsByDeveloperId(Long developerId) {
        if (!developerRepository.existsById(developerId)) {
            throw new ResourceNotFoundException("Developer not found with id: " + developerId);
        }
        return projectRepository.findProjectsByDeveloperId(developerId)
                .stream()
                .map(ProjectResponseDTO::from)
                .collect(Collectors.toList());
    }

    private boolean isNonBlank(String value) {
        return value != null && !value.isBlank();
    }

    private Developer resolveDeveloper(Long developerId) {
        return developerRepository.findById(developerId)
                .orElseThrow(() -> new ResourceNotFoundException("Developer not found with id: " + developerId));
    }

    /**
     * Reconciles project members in-place to respect the unique constraint on (project_id, developer_id).
     */
    private void reconcileMembers(Project project, List<ProjectMemberRequestDTO> memberRequests) {
        Set<Long> requestedDeveloperIds = new HashSet<>();
        for (ProjectMemberRequestDTO req : memberRequests) {
            if (!requestedDeveloperIds.add(req.getDeveloperId())) {
                throw new ConflictException("Duplicate member developerId in project members: " + req.getDeveloperId());
            }
        }

        Map<Long, ProjectMember> existingByDevId = new HashMap<>();
        for (ProjectMember existingMember : project.getMembers()) {
            if (existingMember.getDeveloper() != null) {
                existingByDevId.put(existingMember.getDeveloper().getDeveloperId(), existingMember);
            }
        }

        List<ProjectMember> toRemove = project.getMembers().stream()
                .filter(pm -> pm.getDeveloper() == null
                        || !requestedDeveloperIds.contains(pm.getDeveloper().getDeveloperId()))
                .collect(Collectors.toList());

        if (!toRemove.isEmpty()) {
            project.getMembers().removeAll(toRemove);
            projectMemberRepository.deleteAll(toRemove);
            projectMemberRepository.flush();
        }

        for (ProjectMemberRequestDTO req : memberRequests) {
            MemberRole role = req.getRole() != null ? req.getRole() : MemberRole.CONTRIBUTOR;
            ProjectMember existingMember = existingByDevId.get(req.getDeveloperId());
            if (existingMember != null) {
                existingMember.setMemberRole(role);
            } else {
                Developer memberDev = resolveDeveloper(req.getDeveloperId());
                ProjectMember newMember = new ProjectMember();
                newMember.setProject(project);
                newMember.setDeveloper(memberDev);
                newMember.setMemberRole(role);
                project.getMembers().add(newMember);
            }
        }
    }
}

