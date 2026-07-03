package com.loanmanagement.system.config.kafka;

import com.loanmanagement.system.domains.loan.dtos.PaymentEventPayload;
import com.loanmanagement.system.domains.notification.dtos.OverdueEventPayload;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class KafkaLoanEventPublisher implements LoanEventPublisher{

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private static final String TOPIC_OVERDUE_LOANS = "loan.overdue.events";

    @Override
    public void publishOverdueEvent(UUID customerId, UUID loanId, BigDecimal newAmountDue) {
        OverdueEventPayload payload = new OverdueEventPayload(customerId, loanId, newAmountDue);

        kafkaTemplate.send(TOPIC_OVERDUE_LOANS, loanId.toString(), payload)
                .whenComplete((result, ex) -> {
                    if (ex == null) {
                        log.info("Successfully published overdue event for Loan ID: {}", loanId);
                    } else {
                        log.error("Failed to publish overdue event for Loan ID: {} ", loanId);
                    }
                });
    }

    @Override
    public void publishPaymentReceivedEvent(UUID customerId, UUID loanId, BigDecimal amountPaid, BigDecimal remainingBalance) {
        PaymentEventPayload payload = new PaymentEventPayload(customerId, loanId, amountPaid, remainingBalance);
        kafkaTemplate.send("loan.payment.events", loanId.toString(), payload);
    }
}
