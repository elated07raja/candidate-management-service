package com.recruitcrm.candidate_manager.dto;

import com.recruitcrm.candidate_manager.entity.CandidateStatus;
import jakarta.validation.constraints.*;

import java.util.Set;

public record CandidateRequest(
        @NotBlank(message = "First name is required")
        @Size(max = 100, message = "First name must not exceed 100 characters")
        String firstName,

        @NotBlank(message = "Last name is required")
        @Size(max = 100, message = "Last name must not exceed 100 characters")
        String lastName,

        @NotBlank(message = "Email is required")
        @Email(message = "Email must be a valid email address")
        @Size(max = 255, message = "Email must not exceed 255 characters")
        String email,

        @Pattern(regexp = "^[+]?[0-9\\s()-]{7,25}$", message = "Phone number format is invalid")
        String phone,

        @Size(max = 150, message = "Current role title must not exceed 150 characters")
        String currentRoleTitle,

        @NotNull(message = "Years of experience is required")
        @Min(value = 0, message = "Years of experience cannot be negative")
        @Max(value = 60, message = "Years of experience cannot exceed 60")
        Integer yearsOfExperience,

        @NotNull(message = "Candidate status is required")
        CandidateStatus status,

        @Size(max = 500, message = "Resume URL must not exceed 500 characters")
        String resumeUrl,

        Set<@NotBlank(message = "Skill cannot be blank") String> skills
) {}

