package com.loanmanagement.system.config.kafka;

import java.math.BigDecimal;
import java.util.UUID;

public interface LoanEventPublisher {
    void publishOverdueEvent(UUID customerId, UUID loanId, BigDecimal newAmountDue);

    void publishPaymentReceivedEvent(UUID customerId, UUID loanId, BigDecimal amountPaid, BigDecimal remainingBalance);
}
