package com.loanmanagement.system.domains.loan.dtos;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

public record LoanOriginationRequest(
        @NotNull UUID customerId,
        @NotNull UUID productId,
        @NotNull @DecimalMin("1.00") BigDecimal requestedPrincipal,

        @NotNull @Min(1) Integer numberOfInstallments,

        @NotNull Boolean isConsolidatedBilling,
        @Min(1) @Max(31) Integer consolidatedBillingDay
) {
}
