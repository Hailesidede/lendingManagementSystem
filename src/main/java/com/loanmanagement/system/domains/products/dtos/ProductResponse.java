package com.loanmanagement.system.domains.products.dtos;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record ProductResponse(
        UUID productId,
        String name,
        String description,
        BigDecimal minPrincipalAmount,
        BigDecimal maxPrincipalAmount,
        Integer tenureDuration,
        String tenureType,
        BigDecimal interestRatePercentage,
        List<FeeDto> fees,
        String status
) {
}
