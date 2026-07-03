package com.loanmanagement.system.domains.customer.dtos;

import java.math.BigDecimal;
import java.util.UUID;

public record CustomerResponse(
        UUID customerId,
        String firstName,
        String lastName,
        String email,
        String phoneNumber,
        BigDecimal totalLoanLimit,
        BigDecimal availableLoanLimit,
        String status
) {
}
