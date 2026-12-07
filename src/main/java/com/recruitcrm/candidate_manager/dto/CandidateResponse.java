package com.recruitcrm.candidate_manager.dto;

import com.recruitcrm.candidate_manager.entity.Candidate;
import com.recruitcrm.candidate_manager.entity.CandidateStatus;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record CandidateResponse(
        UUID id,
        String firstName,
        String lastName,
        String email,
        String phone,
        String currentRoleTitle,
        Integer yearsOfExperience,
        CandidateStatus status,
        String resumeUrl,
        Set<String> skills,
        Instant createdAt,
        Instant updatedAt
) {
    public static CandidateResponse fromEntity(Candidate candidate) {
        return new CandidateResponse(
                candidate.getId(),
                candidate.getFirstName(),
                candidate.getLastName(),
                candidate.getEmail(),
                candidate.getPhone(),
                candidate.getCurrentRoleTitle(),
                candidate.getYearsOfExperience(),
                candidate.getStatus(),
                candidate.getResumeUrl(),
                candidate.getSkills() != null ? Set.copyOf(candidate.getSkills()) : Set.of(),
                candidate.getCreatedAt(),
                candidate.getUpdatedAt()
        );
    }
}
