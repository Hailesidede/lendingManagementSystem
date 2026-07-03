package com.loanmanagement.system.domains.products.dtos;

import com.loanmanagement.system.domains.products.enums.FeeCalculationType;
import com.loanmanagement.system.domains.products.enums.FeeTrigger;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record FeeDto(
        @NotBlank String feeName,
        @NotNull FeeTrigger feeTrigger,
        @NotNull FeeCalculationType calculationType,
        @NotNull @DecimalMin("0.0") BigDecimal amount,
        @NotNull @Min(0) Integer applicationGraceDays
) {
}
