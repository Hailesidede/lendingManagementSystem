package com.loanmanagement.system.domains.loan.dtos;

import java.math.BigDecimal;
import java.time.LocalDate;

public record InstallmentScheduleDto(
        Integer installmentNumber,
        LocalDate dueDate,
        BigDecimal amountDue
) {
}
