package com.loanmanagement.system.domains.loan.dtos;

import java.math.BigDecimal;
import java.util.UUID;

public record PaymentEventPayload(
        UUID customerId,
        UUID loanId,
        BigDecimal amountPaid,
        BigDecimal remainingBalance
) {

}
