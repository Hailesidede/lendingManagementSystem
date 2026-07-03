package com.loanmanagement.system.domains.notification.services;

import com.loanmanagement.system.domains.customer.entities.Customer;
import com.loanmanagement.system.domains.notification.entities.CustomerPreference;
import com.loanmanagement.system.domains.notification.entities.NotificationRule;
import com.loanmanagement.system.domains.notification.enums.CommunicationChannel;
import com.loanmanagement.system.domains.notification.repositories.NotificationRuleRepository;
import com.loanmanagement.system.domains.products.entities.LoanProduct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationRuleEngine {

    private final NotificationRuleRepository ruleRepository;


    public Set<CommunicationChannel> determineChannels(
            Customer customer,
            CustomerPreference preference,
            LoanProduct product,
            String templateCode) {

        Set<CommunicationChannel> targetChannels = new HashSet<>();

        // 1. Fetch DB-Configured Rules for this exact context[cite: 1]
        List<NotificationRule> applicableRules = ruleRepository.findApplicableRules(
                templateCode,
                customer.getCustomerSegment(),
                product.getName()
        );

        if (!applicableRules.isEmpty()) {
            // Apply the highest priority rule configured by the business
            NotificationRule winningRule = applicableRules.get(0);
            log.info("Applied Notification Rule ID {} (Priority: {}) for Template {}",
                    winningRule.getId(), winningRule.getPriority(), templateCode);

            targetChannels.addAll(winningRule.getEnforcedChannels());
        }

        // 2. Fallback to Individual Customer Preference if no business rules override[cite: 1]
        if (targetChannels.isEmpty()) {
            targetChannels.add(preference.getPrimaryChannel());
        }

        // 3. Opt-Out Enforcement (Legal Boundary)[cite: 1]
        // We strip channels the user has explicitly disabled.
        targetChannels.removeIf(channel -> !isChannelEnabled(channel, preference));

        // 4. System of Record Fallback
        if (targetChannels.isEmpty()) {
            log.warn("All preferred channels disabled for customer {}. Defaulting to Email.", customer.getCustomerExternalId());
            targetChannels.add(CommunicationChannel.EMAIL);
        }

        return targetChannels;
    }

    private boolean isChannelEnabled(CommunicationChannel channel, CustomerPreference pref) {
        return switch (channel) {
            case EMAIL -> pref.isEmailEnabled();
            case SMS -> pref.isSmsEnabled();
            case PUSH_NOTIFICATION -> pref.isPushEnabled();
        };
    }
}
