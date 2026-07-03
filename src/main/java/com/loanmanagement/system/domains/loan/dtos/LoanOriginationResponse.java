package com.loanmanagement.system.domains.loan.dtos;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record LoanOriginationResponse(
        UUID loanId,
        String status,
        BigDecimal principalAmount,
        BigDecimal totalAmountDue,
        List<InstallmentScheduleDto> schedule
) {
}
