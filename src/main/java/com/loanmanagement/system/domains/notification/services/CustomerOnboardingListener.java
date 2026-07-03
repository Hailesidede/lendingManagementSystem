package com.loanmanagement.system.domains.notification.services;

import com.loanmanagement.system.core.events.CustomerRegisteredEvent;
import com.loanmanagement.system.domains.notification.entities.CustomerPreference;
import com.loanmanagement.system.domains.notification.repositories.CustomerPreferenceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class CustomerOnboardingListener {

    private final CustomerPreferenceRepository preferenceRepository;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleCustomerRegistration(CustomerRegisteredEvent event) {
        log.info("Notification Module intercepted registration for Customer {}. Provisioning default preferences.",
                event.customerExternalId());
        CustomerPreference defaultPrefs = CustomerPreference.defaultPreferences(event.customerExternalId());
        preferenceRepository.save(defaultPrefs);
        log.info("Successfully provisioned communication preferences for Customer {}", event.customerExternalId());
    }
}
