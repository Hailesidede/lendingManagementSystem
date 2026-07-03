package com.loanmanagement.system.domains.notification.dtos;

import java.math.BigDecimal;
import java.util.UUID;

public record OverdueEventPayload(
        UUID customerId,
        UUID loanId,
        BigDecimal amountDue
) {
}
