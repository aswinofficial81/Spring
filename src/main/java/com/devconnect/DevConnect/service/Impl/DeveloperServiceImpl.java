
package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.DeveloperResponseDTO;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequestDTO;
import com.devconnect.DevConnect.exception.ConflictException;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.SkillRepository;
import com.devconnect.DevConnect.service.DeveloperService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class DeveloperServiceImpl implements DeveloperService {

    private final DeveloperRepository developerRepository;
    private final SkillRepository skillRepository;

    public DeveloperServiceImpl(DeveloperRepository developerRepository, SkillRepository skillRepository) {
        this.developerRepository = developerRepository;
        this.skillRepository = skillRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponseDTO> getAllDevelopers() {
        return developerRepository.findAll()
                .stream()
                .map(DeveloperResponseDTO::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public DeveloperResponseDTO getDeveloperByID(Long developerId) {
        Developer developer = developerRepository.findById(developerId)
                .orElseThrow(() -> new ResourceNotFoundException("Developer not found with id: " + developerId));
        return DeveloperResponseDTO.from(developer);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponseDTO> getDevelopersBySkill(String skill) {
        if (skill == null || skill.isBlank()) {
            return List.of();
        }
        return developerRepository.findDevelopersBySkill(skill.trim())
                .stream()
                .map(DeveloperResponseDTO::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public DeveloperResponseDTO addDeveloper(CreateDeveloperRequestDTO requestDTO) {
        String normalizedGitHub = normalizeOptional(requestDTO.getGitHubUrl());
        String normalizedLinkedIn = normalizeOptional(requestDTO.getLinkedInUrl());

        if (developerRepository.existsByEmailOrPhoneNumber(requestDTO.getEmail(), requestDTO.getPhoneNumber())) {
            throw new ConflictException("A developer with this email or phone number already exists");
        }
        if (normalizedGitHub != null
                && developerRepository.existsByGithubInURL(normalizedGitHub)) {
            throw new ConflictException("A developer with this GitHub URL already exists");
        }
        if (normalizedLinkedIn != null
                && developerRepository.existsByLinkedInURL(normalizedLinkedIn)) {
            throw new ConflictException("A developer with this LinkedIn URL already exists");
        }

        Developer newDeveloper = new Developer();
        newDeveloper.setName(requestDTO.getName().trim());
        newDeveloper.setEmail(requestDTO.getEmail().trim());
        newDeveloper.setPhoneNumber(requestDTO.getPhoneNumber().trim());
        newDeveloper.setBio(requestDTO.getBio().trim());
        newDeveloper.setCity(normalizeOptional(requestDTO.getCity()));
        newDeveloper.setYearsOfExperience(requestDTO.getYearsOfExperience());
        newDeveloper.setGithubInURL(normalizedGitHub);
        newDeveloper.setLinkedInURL(normalizedLinkedIn);

        if (requestDTO.getSkills() != null) {
            newDeveloper.setSkills(resolveSkills(requestDTO.getSkills()));
        }

        Developer savedDeveloper = developerRepository.save(newDeveloper);
        return DeveloperResponseDTO.from(savedDeveloper);
    }

    @Override
    @Transactional
    public DeveloperResponseDTO replaceDeveloper(Long developerId, UpdateDeveloperRequestDTO requestDTO) {
        Developer existing = developerRepository.findById(developerId)
                .orElseThrow(() -> new ResourceNotFoundException("Developer not found with id: " + developerId));

        String normalizedGitHub = normalizeOptional(requestDTO.getGitHubUrl());
        String normalizedLinkedIn = normalizeOptional(requestDTO.getLinkedInUrl());

        validateUniqueConstraintsForUpdate(
                developerId,
                requestDTO.getEmail().trim(),
                requestDTO.getPhoneNumber().trim(),
                normalizedGitHub,
                normalizedLinkedIn
        );

        existing.setName(requestDTO.getName().trim());
        existing.setEmail(requestDTO.getEmail().trim());
        existing.setPhoneNumber(requestDTO.getPhoneNumber().trim());
        existing.setBio(requestDTO.getBio().trim());
        existing.setCity(normalizeOptional(requestDTO.getCity()));
        existing.setYearsOfExperience(requestDTO.getYearsOfExperience());
        existing.setGithubInURL(normalizedGitHub);
        existing.setLinkedInURL(normalizedLinkedIn);
        existing.setSkills(resolveSkills(requestDTO.getSkills()));

        Developer saved = developerRepository.save(existing);
        return DeveloperResponseDTO.from(saved);
    }

    @Override
    @Transactional
    public DeveloperResponseDTO updateDeveloper(Long developerId, PatchDeveloperRequestDTO requestDTO) {
        Developer existing = developerRepository.findById(developerId)
                .orElseThrow(() -> new ResourceNotFoundException("Developer not found with id: " + developerId));

        String normalizedGitHub = normalizeOptional(requestDTO.getGitHubUrl());
        String normalizedLinkedIn = normalizeOptional(requestDTO.getLinkedInUrl());

        if (isNonBlank(requestDTO.getEmail())
                && developerRepository.existsByEmailAndDeveloperIdNot(requestDTO.getEmail().trim(), developerId)) {
            throw new ConflictException("A developer with this email already exists");
        }
        if (isNonBlank(requestDTO.getPhoneNumber())
                && developerRepository.existsByPhoneNumberAndDeveloperIdNot(requestDTO.getPhoneNumber().trim(), developerId)) {
            throw new ConflictException("A developer with this phone number already exists");
        }
        if (normalizedGitHub != null
                && developerRepository.existsByGithubInURLAndDeveloperIdNot(normalizedGitHub, developerId)) {
            throw new ConflictException("A developer with this GitHub URL already exists");
        }
        if (normalizedLinkedIn != null
                && developerRepository.existsByLinkedInURLAndDeveloperIdNot(normalizedLinkedIn, developerId)) {
            throw new ConflictException("A developer with this LinkedIn URL already exists");
        }

        if (isNonBlank(requestDTO.getName())) {
            existing.setName(requestDTO.getName().trim());
        }
        if (isNonBlank(requestDTO.getEmail())) {
            existing.setEmail(requestDTO.getEmail().trim());
        }
        if (isNonBlank(requestDTO.getPhoneNumber())) {
            existing.setPhoneNumber(requestDTO.getPhoneNumber().trim());
        }
        if (isNonBlank(requestDTO.getBio())) {
            existing.setBio(requestDTO.getBio().trim());
        }
        if (requestDTO.getCity() != null) {
            existing.setCity(normalizeOptional(requestDTO.getCity()));
        }
        if (requestDTO.getYearsOfExperience() != null) {
            existing.setYearsOfExperience(requestDTO.getYearsOfExperience());
        }
        if (requestDTO.getGitHubUrl() != null) {
            existing.setGithubInURL(normalizedGitHub);
        }
        if (requestDTO.getLinkedInUrl() != null) {
            existing.setLinkedInURL(normalizedLinkedIn);
        }
        if (requestDTO.getSkills() != null) {
            existing.setSkills(resolveSkills(requestDTO.getSkills()));
        }

        Developer saved = developerRepository.save(existing);
        return DeveloperResponseDTO.from(saved);
    }

    private void validateUniqueConstraintsForUpdate(
            Long developerId,
            String email,
            String phoneNumber,
            String gitHubUrl,
            String linkedInUrl) {
        if (developerRepository.existsByEmailAndDeveloperIdNot(email, developerId)) {
            throw new ConflictException("A developer with this email already exists");
        }
        if (developerRepository.existsByPhoneNumberAndDeveloperIdNot(phoneNumber, developerId)) {
            throw new ConflictException("A developer with this phone number already exists");
        }
        if (isNonBlank(gitHubUrl) && developerRepository.existsByGithubInURLAndDeveloperIdNot(gitHubUrl, developerId)) {
            throw new ConflictException("A developer with this GitHub URL already exists");
        }
        if (isNonBlank(linkedInUrl) && developerRepository.existsByLinkedInURLAndDeveloperIdNot(linkedInUrl, developerId)) {
            throw new ConflictException("A developer with this LinkedIn URL already exists");
        }
    }

    private List<Skill> resolveSkills(List<String> skillNames) {
        if (skillNames == null || skillNames.isEmpty()) {
            return new ArrayList<>();
        }
        Set<String> seenLower = new LinkedHashSet<>();
        List<Skill> resolved = new ArrayList<>();
        for (String rawName : skillNames) {
            if (!isNonBlank(rawName)) {
                continue;
            }
            String trimmed = rawName.trim();
            String lower = trimmed.toLowerCase();
            if (!seenLower.add(lower)) {
                continue;
            }
            Skill skill = skillRepository.findByNameIgnoreCase(trimmed)
                    .orElseGet(() -> skillRepository.save(new Skill(trimmed, "GENERAL")));
            resolved.add(skill);
        }
        return resolved;
    }

    private boolean isNonBlank(String value) {
        return value != null && !value.isBlank();
    }

    private String normalizeOptional(String value) {
        return isNonBlank(value) ? value.trim() : null;
    }
}
