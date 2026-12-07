package com.recruitcrm.candidate_manager.service;

import com.recruitcrm.candidate_manager.dto.CandidateRequest;
import com.recruitcrm.candidate_manager.dto.CandidateResponse;
import com.recruitcrm.candidate_manager.entity.Candidate;
import com.recruitcrm.candidate_manager.entity.CandidateStatus;
import com.recruitcrm.candidate_manager.exception.DuplicateResourceException;
import com.recruitcrm.candidate_manager.exception.ResourceNotFoundException;
import com.recruitcrm.candidate_manager.repository.CandidateRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CandidateServiceTest {

    @Mock
    private CandidateRepository candidateRepository;

    @InjectMocks
    private CandidateService candidateService;

    @Test
    void createCandidate_Success() {
        CandidateRequest request = new CandidateRequest(
                "Jane", "Doe", "jane@example.com", "+1234567890",
                "Backend Engineer", 5, CandidateStatus.APPLIED, null, Set.of("Java", "Spring")
        );

        when(candidateRepository.existsByEmailIgnoreCase("jane@example.com")).thenReturn(false);
        when(candidateRepository.save(any(Candidate.class))).thenAnswer(inv -> {
            Candidate c = inv.getArgument(0);
            c.setId(UUID.randomUUID());
            return c;
        });

        CandidateResponse response = candidateService.createCandidate(request);

        assertNotNull(response.id());
        assertEquals("Jane", response.firstName());
        assertEquals("jane@example.com", response.email());
        verify(candidateRepository).save(any(Candidate.class));
    }

    @Test
    void createCandidate_DuplicateEmail_ThrowsException() {
        CandidateRequest request = new CandidateRequest(
                "Jane", "Doe", "jane@example.com", null,
                "Backend Engineer", 5, CandidateStatus.APPLIED, null, Set.of("Java")
        );

        when(candidateRepository.existsByEmailIgnoreCase("jane@example.com")).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> candidateService.createCandidate(request));
        verify(candidateRepository, never()).save(any());
    }

    @Test
    void getCandidateById_NotFound_ThrowsException() {
        UUID randomId = UUID.randomUUID();
        when(candidateRepository.findById(randomId)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> candidateService.getCandidateById(randomId));
    }

    @Test
    void searchCandidates_InvalidExperienceRange_ThrowsException() {
        assertThrows(IllegalArgumentException.class, () ->
                candidateService.searchCandidates(null, null, 10, 3, null, null)
        );
    }
}
