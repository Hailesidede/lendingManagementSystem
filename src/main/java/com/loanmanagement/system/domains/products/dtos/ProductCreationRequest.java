package com.loanmanagement.system.domains.products.dtos;

import com.loanmanagement.system.domains.products.enums.FeeCalculationType;
import com.loanmanagement.system.domains.products.enums.TenureType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.List;

public record ProductCreationRequest(
        @NotBlank String name,
        String description,
        @NotNull @Min(1) BigDecimal minPrincipalAmount,
        @NotNull BigDecimal maxPrincipalAmount,
        @NotNull @Min(1) Integer tenureDuration,
        @NotNull TenureType tenureType,
        @NotNull @DecimalMin("0.0") BigDecimal interestRatePercentage,
        @Valid @NotNull List<FeeDto> fees
) {
}
