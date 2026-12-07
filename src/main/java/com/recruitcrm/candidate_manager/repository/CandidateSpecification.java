package com.recruitcrm.candidate_manager.repository;

import com.recruitcrm.candidate_manager.entity.Candidate;
import com.recruitcrm.candidate_manager.entity.CandidateStatus;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class CandidateSpecification {

    private CandidateSpecification() {}

    public static Specification<Candidate> withFilters(
            String keyword,
            CandidateStatus status,
            Integer minExperience,
            Integer maxExperience,
            Set<String> skills
    ) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // 1. Keyword search across firstName, lastName, email, or currentRoleTitle
            if (StringUtils.hasText(keyword)) {
                String pattern = "%" + keyword.trim().toLowerCase() + "%";
                Predicate firstNameMatch = cb.like(cb.lower(root.get("firstName")), pattern);
                Predicate lastNameMatch = cb.like(cb.lower(root.get("lastName")), pattern);
                Predicate emailMatch = cb.like(cb.lower(root.get("email")), pattern);
                Predicate roleMatch = cb.like(cb.lower(root.get("currentRoleTitle")), pattern);
                predicates.add(cb.or(firstNameMatch, lastNameMatch, emailMatch, roleMatch));
            }

            // 2. Exact match on pipeline status
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }

            // 3. Experience range filtering
            if (minExperience != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("yearsOfExperience"), minExperience));
            }
            if (maxExperience != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("yearsOfExperience"), maxExperience));
            }

            // 4. Filter by any matching skill (case-insensitive)
            if (skills != null && !skills.isEmpty()) {
                query.distinct(true); // Prevent duplicate rows when joining @ElementCollection
                Join<Candidate, String> skillJoin = root.join("skills", JoinType.INNER);
                List<String> normalizedSkills = skills.stream()
                        .map(s -> s.trim().toLowerCase())
                        .toList();
                predicates.add(cb.lower(skillJoin).in(normalizedSkills));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
