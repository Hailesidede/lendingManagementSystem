package com.loanmanagement.system.domains.loan.dtos;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record RepaymentResponse(
        UUID transactionId,
        UUID loanId,
        BigDecimal amountApplied,
        BigDecimal remainingLoanBalance,
        String loanStatus,
        LocalDateTime processedAt
) {
}
