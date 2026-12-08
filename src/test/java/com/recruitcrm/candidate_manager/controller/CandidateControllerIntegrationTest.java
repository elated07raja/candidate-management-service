package com.recruitcrm.candidate_manager.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.recruitcrm.candidate_manager.dto.CandidateRequest;
import com.recruitcrm.candidate_manager.entity.CandidateStatus;
import com.recruitcrm.candidate_manager.repository.CandidateRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Set;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CandidateControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    private CandidateRepository candidateRepository;

    @BeforeEach
    void setUp() {
        candidateRepository.deleteAll();
    }

    @Test
    void fullCrudAndMultiCriteriaFilterFlow() throws Exception {
        CandidateRequest alice = new CandidateRequest(
                "Alice", "Smith", "alice@example.com", "+15551112222",
                "Senior Java Developer", 6, CandidateStatus.INTERVIEWING, null, Set.of("Java", "PostgreSQL")
        );
        CandidateRequest bob = new CandidateRequest(
                "Bob", "Jones", "bob@example.com", "+15553334444",
                "Frontend Engineer", 2, CandidateStatus.APPLIED, null, Set.of("React", "TypeScript")
        );

        // 1. Create Alice
        String aliceJson = mockMvc.perform(post("/api/v1/candidates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(alice)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.firstName").value("Alice"))
                .andReturn().getResponse().getContentAsString();

        String aliceId = objectMapper.readTree(aliceJson).get("id").asText();

        // 2. Create Bob
        mockMvc.perform(post("/api/v1/candidates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(bob)))
                .andExpect(status().isCreated());

        // 2b. Duplicate active email -> 409 Conflict
        mockMvc.perform(post("/api/v1/candidates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(alice)))
                .andExpect(status().isConflict());


        // 3. Multi-criteria filter: status=INTERVIEWING & minExp=4 & skills=Java
        mockMvc.perform(get("/api/v1/candidates")
                        .param("status", "INTERVIEWING")
                        .param("minExp", "4")
                        .param("skills", "Java"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].email").value("alice@example.com"));

        // 4. Soft delete Alice and verify 404 on subsequent GET
        mockMvc.perform(delete("/api/v1/candidates/{id}", aliceId))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/candidates/{id}", aliceId))
                .andExpect(status().isNotFound());

        // 5. Re-create candidate with previously soft-deleted email -> should succeed (201 Created)
        mockMvc.perform(post("/api/v1/candidates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(alice)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("alice@example.com"));

    }

    @Test
    void createCandidate_InvalidInput_Returns400() throws Exception {
        CandidateRequest invalid = new CandidateRequest(
                "", "", "not-an-email", "123",
                null, -5, null, null, Set.of()
        );

        mockMvc.perform(post("/api/v1/candidates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.firstName").exists());
    }

    @Test
    void invalidRouteMethodMediaTypeAndSort_ReturnProperHttpStatuses() throws Exception {
        // 1. Unknown route -> 404 Not Found
        mockMvc.perform(get("/api/v1/unknown-route"))
                .andExpect(status().isNotFound());

        // 2. Wrong HTTP method (DELETE on collection root) -> 405 Method Not Allowed
        mockMvc.perform(delete("/api/v1/candidates"))
                .andExpect(status().isMethodNotAllowed());

        // 3. Unsupported Content-Type -> 415 Unsupported Media Type
        mockMvc.perform(post("/api/v1/candidates")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("plain text body"))
                .andExpect(status().isUnsupportedMediaType());

        // 4. Invalid sort property -> 400 Bad Request
        mockMvc.perform(get("/api/v1/candidates")
                        .param("sort", "nonExistentField,asc"))
                .andExpect(status().isBadRequest());
    }

}
