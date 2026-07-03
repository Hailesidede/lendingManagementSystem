package com.loanmanagement.system.domains.notification.controller;

import com.loanmanagement.system.domains.notification.dtos.PreferenceResponse;
import com.loanmanagement.system.domains.notification.dtos.PreferenceUpdateRequest;
import com.loanmanagement.system.domains.notification.services.CustomerPreferenceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/customers/{customerId}/preferences")
@RequiredArgsConstructor
public class CustomerPreferenceController {

    private final CustomerPreferenceService preferenceService;

    @PutMapping
    public ResponseEntity<PreferenceResponse> updateCustomerPreferences(
            @PathVariable UUID customerId,
            @Valid @RequestBody PreferenceUpdateRequest request) {

        return ResponseEntity.ok(preferenceService.updatePreferences(customerId, request));
    }
}
