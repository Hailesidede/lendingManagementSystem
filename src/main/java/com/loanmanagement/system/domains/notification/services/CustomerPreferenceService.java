package com.loanmanagement.system.domains.notification.services;

import com.loanmanagement.system.core.exceptions.ResourceNotFoundException;
import com.loanmanagement.system.domains.notification.dtos.PreferenceResponse;
import com.loanmanagement.system.domains.notification.dtos.PreferenceUpdateRequest;
import com.loanmanagement.system.domains.notification.entities.CustomerPreference;
import com.loanmanagement.system.domains.notification.repositories.CustomerPreferenceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class CustomerPreferenceService {

    private final CustomerPreferenceRepository preferenceRepository;

    public PreferenceResponse updatePreferences(UUID customerId, PreferenceUpdateRequest request) {
        CustomerPreference preference = preferenceRepository.findByCustomerExternalId(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Preferences not found for customer: " + customerId));

        preference.setPrimaryChannel(request.primaryChannel());
        preference.setEmailEnabled(request.emailEnabled());
        preference.setSmsEnabled(request.smsEnabled());
        preference.setPushEnabled(request.pushEnabled());

        preferenceRepository.save(preference);

        return new PreferenceResponse(
                preference.getCustomerExternalId(),
                preference.getPrimaryChannel(),
                preference.isEmailEnabled(),
                preference.isSmsEnabled(),
                preference.isPushEnabled()
        );
    }
}
