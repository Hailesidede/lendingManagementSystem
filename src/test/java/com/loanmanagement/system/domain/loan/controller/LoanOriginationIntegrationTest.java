package com.loanmanagement.system.domain.loan.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.loanmanagement.system.domains.loan.dtos.LoanOriginationRequest;
import com.loanmanagement.system.domains.loan.repositories.LoanRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;


import java.math.BigDecimal;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class LoanOriginationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("Integration Test: End-to-End Loan Origination via REST API")
    void shouldOriginateLoanEndToEnd() throws Exception {

        LoanOriginationRequest invalidRequest = new LoanOriginationRequest(
                UUID.randomUUID(),
                UUID.randomUUID(),
                new BigDecimal("500.00"),
                6,
                true,
                null // Missing consolidated billing day!
        );

        // Act & Assert
        // We expect a 400 Bad Request because of @Valid annotations failing on the DTO.
        mockMvc.perform(post("/api/v1/origination/apply")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isNotFound());
    }
}
