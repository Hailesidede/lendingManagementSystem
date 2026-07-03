package com.loanmanagement.system.domains.notification.services;

import com.loanmanagement.system.domains.customer.entities.Customer;
import com.loanmanagement.system.domains.customer.repositories.CustomerRepository;
import com.loanmanagement.system.domains.loan.repositories.LoanRepository;
import com.loanmanagement.system.domains.notification.entities.CustomerPreference;
import com.loanmanagement.system.domains.notification.entities.NotificationHistory;
import com.loanmanagement.system.domains.notification.entities.NotificationTemplate;
import com.loanmanagement.system.domains.notification.enums.CommunicationChannel;
import com.loanmanagement.system.domains.notification.enums.NotificationStatus;
import com.loanmanagement.system.domains.notification.repositories.CustomerPreferenceRepository;
import com.loanmanagement.system.domains.notification.repositories.NotificationHistoryRepository;
import com.loanmanagement.system.domains.notification.repositories.NotificationTemplateRepository;
import com.loanmanagement.system.domains.notification.strategy.NotificationSenderStrategy;
import com.loanmanagement.system.domains.notification.strategy.TemplateCompiler;
import com.loanmanagement.system.domains.products.entities.LoanProduct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationDispatcher {

    private final CustomerRepository customerRepository;
    private final CustomerPreferenceRepository preferenceRepository;
    private final LoanRepository loanRepository;
    private final NotificationTemplateRepository templateRepository;
    private final NotificationHistoryRepository historyRepository;

    private final TemplateCompiler templateCompiler;
    private final NotificationRuleEngine ruleEngine;
    private final List<NotificationSenderStrategy> senderStrategies;


    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void dispatch(UUID customerId, UUID loanId, String templateCode, Map<String, String> payload) {

        // 1. Fetch Aggregates & Context
        Customer customer = customerRepository.findByCustomerExternalId(customerId)
                .orElseThrow(() -> new IllegalArgumentException("Customer record missing for ID: " + customerId));

        LoanProduct product = loanRepository.findByLoanExternalId(loanId)
                .orElseThrow(() -> new IllegalArgumentException("Loan record missing for ID: " + loanId))
                .getProduct();

        CustomerPreference preference = preferenceRepository.findByCustomerExternalId(customerId)
                .orElseGet(() -> {
                    log.warn("Preferences missing for customer {}. Supplying strict fallback defaults.", customerId);
                    return CustomerPreference.defaultPreferences(customerId);
                });

        NotificationTemplate template = templateRepository.findByTemplateCode(templateCode)
                .orElseThrow(() -> new IllegalStateException("Notification template missing in DB: " + templateCode));

        // 2. Evaluate Dynamic Rules using the Engine[cite: 1]
        Set<CommunicationChannel> targetChannels = ruleEngine.determineChannels(customer, preference, product, templateCode);

        // 3. Compile Content
        String compiledBody = templateCompiler.compile(template.getBodyTemplate(), payload);
        String compiledSubject = templateCompiler.compile(template.getSubject(), payload);

        // 4. Iterate and Dispatch
        for (CommunicationChannel channel : targetChannels) {
            executeDispatchStrategy(customer, templateCode, channel, compiledSubject, compiledBody);
        }
    }

    private void executeDispatchStrategy(Customer customer, String templateCode, CommunicationChannel channel, String subject, String body) {
        String recipientAddress = resolveAddress(customer, channel);

        NotificationHistory auditRecord = historyRepository.save(NotificationHistory.builder()
                .customerExternalId(customer.getCustomerExternalId())
                .templateCode(templateCode)
                .channel(channel)
                .recipientAddress(recipientAddress)
                .compiledContent(body)
                .status(NotificationStatus.PENDING)
                .build());

        try {
            NotificationSenderStrategy strategy = getStrategy(channel);
            strategy.send(recipientAddress, subject, body);

            auditRecord.setStatus(NotificationStatus.SENT);
            log.info("Successfully executed dispatch for {} via {}", templateCode, channel);

        } catch (Exception ex) {
            log.error("Failed to execute dispatch to {}", recipientAddress, ex);
            auditRecord.setStatus(NotificationStatus.FAILED);
            auditRecord.setFailureReason(ex.getMessage());
            throw ex; // Bubble up exception to trigger Kafka retry mechanisms
        } finally {
            auditRecord.setProcessedAt(LocalDateTime.now());
            historyRepository.save(auditRecord);
        }
    }

    private NotificationSenderStrategy getStrategy(CommunicationChannel channel) {
        return senderStrategies.stream()
                .filter(s -> s.supports(channel))
                .findFirst()
                .orElseThrow(() -> new UnsupportedOperationException("No integration strategy configured for channel: " + channel));
    }

    private String resolveAddress(Customer customer, CommunicationChannel channel) {
        return switch (channel) {
            case EMAIL -> customer.getEmail();
            case SMS, PUSH_NOTIFICATION -> customer.getPhoneNumber();
        };
    }

    private NotificationHistory createAuditRecord(UUID customerId, String templateCode, CommunicationChannel channel, String address, String content) {
        return historyRepository.save(NotificationHistory.builder()
                .customerExternalId(customerId)
                .templateCode(templateCode)
                .channel(channel)
                .recipientAddress(address)
                .compiledContent(content)
                .status(NotificationStatus.PENDING)
                .build());
    }
}
