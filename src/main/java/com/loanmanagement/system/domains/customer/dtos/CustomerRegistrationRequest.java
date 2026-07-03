package com.loanmanagement.system.domains.customer.dtos;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record CustomerRegistrationRequest(
        @NotBlank(message = "First name is mandatory") String firstName,
        @NotBlank(message = "Last name is mandatory") String lastName,
        @Email(message = "Invalid email formatting") String email,
        @NotBlank(message = "Phone number is mandatory") String phoneNumber,
        @NotBlank(message = "National ID is required") String nationalId,
        @NotNull(message = "Base credit score is required") Integer creditScore,
        @NotNull(message = "Requested loan limit is required") @Min(0) BigDecimal totalLoanLimit
) {
}
