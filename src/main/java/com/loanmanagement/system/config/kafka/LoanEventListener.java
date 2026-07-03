package com.loanmanagement.system.config.kafka;

import com.loanmanagement.system.domains.loan.dtos.PaymentEventPayload;
import com.loanmanagement.system.domains.notification.dtos.OverdueEventPayload;
import com.loanmanagement.system.domains.notification.enums.CommunicationChannel;
import com.loanmanagement.system.domains.notification.services.NotificationDispatcher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.DltHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.retry.annotation.Backoff;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class LoanEventListener {

    private final NotificationDispatcher notificationDispatcher;

    @RetryableTopic(
            attempts = "3",
            backoff = @Backoff(delay = 2000, multiplier = 2.0),
            autoCreateTopics = "true"
    )
    @KafkaListener(topics = "loan.overdue.events", groupId = "lending-notification-group")
    public void handleOverdueEvent(OverdueEventPayload payload) {
        log.info("Consuming Kafka event for overdue loan: {}", payload.loanId());

        Map<String, String> variables = new HashMap<>();
        variables.put("loanId", payload.loanId().toString());
        variables.put("amountDue", payload.amountDue().toPlainString());

        notificationDispatcher.dispatch(
                payload.customerId(),
                payload.loanId(),
                "OVERDUE_ALERT_TEMPLATE",
                variables
        );
    }

    @RetryableTopic(
            attempts = "3",
            backoff = @Backoff(delay = 2000, multiplier = 2.0),
            autoCreateTopics = "true"
    )
    @KafkaListener(topics = "loan.payment.events", groupId = "lending-notification-group")
    public void handlePaymentEvent(PaymentEventPayload payload) {
        log.info("Consuming Kafka event for payment received on loan: {}", payload.loanId());

        Map<String, String> variables = new HashMap<>();
        variables.put("loanId", payload.loanId().toString());
        variables.put("amountPaid", payload.amountPaid().toPlainString());
        variables.put("remainingBalance", payload.remainingBalance().toPlainString());

        notificationDispatcher.dispatch(
                payload.customerId(),
                payload.loanId(),
                "PAYMENT_RECEIPT_TEMPLATE",
                variables
        );
    }

    @DltHandler
    public void handleDeadLetterQueue(Object payload,
                                      @Header(KafkaHeaders.EXCEPTION_MESSAGE) String errorMessage,
                                      @Header(KafkaHeaders.ORIGINAL_TOPIC) String originalTopic) {
        log.error("CRITICAL ALARM: Event from topic {} moved to DLQ. Payload: {}. Reason: {}",
                originalTopic, payload, errorMessage);
    }
}
