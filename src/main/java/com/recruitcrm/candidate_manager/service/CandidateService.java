package com.recruitcrm.candidate_manager.service;

import com.recruitcrm.candidate_manager.dto.CandidateRequest;
import com.recruitcrm.candidate_manager.dto.CandidateResponse;
import com.recruitcrm.candidate_manager.entity.Candidate;
import com.recruitcrm.candidate_manager.entity.CandidateStatus;
import com.recruitcrm.candidate_manager.exception.DuplicateResourceException;
import com.recruitcrm.candidate_manager.exception.ResourceNotFoundException;
import com.recruitcrm.candidate_manager.repository.CandidateRepository;
import com.recruitcrm.candidate_manager.repository.CandidateSpecification;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class CandidateService {

    private final CandidateRepository candidateRepository;

    @Transactional
    public CandidateResponse createCandidate(CandidateRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        if (candidateRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateResourceException("Candidate with email '" + request.email() + "' already exists");
        }

        Candidate candidate = Candidate.builder()
                .firstName(request.firstName().trim())
                .lastName(request.lastName().trim())
                .email(normalizedEmail)
                .phone(request.phone() != null ? request.phone().trim() : null)
                .currentRoleTitle(request.currentRoleTitle() != null ? request.currentRoleTitle().trim() : null)
                .yearsOfExperience(request.yearsOfExperience())
                .status(request.status())
                .resumeUrl(request.resumeUrl() != null ? request.resumeUrl().trim() : null)
                .skills(normalizeSkills(request.skills()))
                .build();

        Candidate saved = candidateRepository.save(candidate);
        log.info("Created new candidate with id={} and status={}", saved.getId(), saved.getStatus());
        return CandidateResponse.fromEntity(saved);
    }

    @Transactional(readOnly = true)
    public CandidateResponse getCandidateById(UUID id) {
        Candidate candidate = findActiveCandidate(id);
        return CandidateResponse.fromEntity(candidate);
    }

    @Transactional(readOnly = true)
    public Page<CandidateResponse> searchCandidates(
            String keyword,
            CandidateStatus status,
            Integer minExperience,
            Integer maxExperience,
            Set<String> skills,
            Pageable pageable
    ) {
        if (minExperience != null && maxExperience != null && minExperience > maxExperience) {
            throw new IllegalArgumentException("minExp cannot be greater than maxExp");
        }

        Specification<Candidate> spec = CandidateSpecification.withFilters(
                keyword, status, minExperience, maxExperience, skills
        );

        return candidateRepository.findAll(spec, pageable)
                .map(CandidateResponse::fromEntity);
    }

    @Transactional
    public CandidateResponse updateCandidate(UUID id, CandidateRequest request) {
        Candidate existing = findActiveCandidate(id);
        String normalizedEmail = request.email().trim().toLowerCase();

        if (candidateRepository.existsByEmailIgnoreCaseAndIdNot(normalizedEmail, id)) {
            throw new DuplicateResourceException("Another candidate already uses email '" + request.email() + "'");
        }

        existing.setFirstName(request.firstName().trim());
        existing.setLastName(request.lastName().trim());
        existing.setEmail(normalizedEmail);
        existing.setPhone(request.phone() != null ? request.phone().trim() : null);
        existing.setCurrentRoleTitle(request.currentRoleTitle() != null ? request.currentRoleTitle().trim() : null);
        existing.setYearsOfExperience(request.yearsOfExperience());
        existing.setStatus(request.status());
        existing.setResumeUrl(request.resumeUrl() != null ? request.resumeUrl().trim() : null);
        existing.setSkills(normalizeSkills(request.skills()));

        Candidate updated = candidateRepository.save(existing);
        log.info("Updated candidate with id={}", updated.getId());
        return CandidateResponse.fromEntity(updated);
    }

    @Transactional
    public void deleteCandidate(UUID id) {
        Candidate existing = findActiveCandidate(id);
        existing.setDeleted(true);
        candidateRepository.save(existing);
        log.info("Soft-deleted candidate with id={}", id);
    }

    private Candidate findActiveCandidate(UUID id) {
        return candidateRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Candidate not found with id: " + id));
    }

    private Set<String> normalizeSkills(Set<String> skills) {
        if (skills == null || skills.isEmpty()) {
            return new HashSet<>();
        }
        Set<String> cleaned = new HashSet<>();
        for (String skill : skills) {
            if (skill != null && !skill.isBlank()) {
                cleaned.add(skill.trim());
            }
        }
        return cleaned;
    }
}
