package com.loanmanagement.system.domains.loan.utils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;

public class FinancialMathUtils {

    private FinancialMathUtils() {}

    public static LocalDate resolveSafeBillingDate(LocalDate baseDate, int preferredDay) {
        YearMonth yearMonth = YearMonth.from(baseDate);
        int safeDay = Math.min(preferredDay, yearMonth.lengthOfMonth());
        return yearMonth.atDay(safeDay);
    }

    public static BigDecimal calculateTotalInterest(BigDecimal principal, BigDecimal ratePercentage) {
        return principal.multiply(ratePercentage)
                .divide(new BigDecimal("100"), 4, RoundingMode.HALF_EVEN);
    }

    public static BigDecimal divideEqually(BigDecimal total, int divisor) {
        return total.divide(BigDecimal.valueOf(divisor), 2, RoundingMode.HALF_EVEN);
    }

    public static BigDecimal calculateDailyInterest(BigDecimal totalInterest, int totalTenureDays) {
        return totalInterest.divide(BigDecimal.valueOf(totalTenureDays), 4, RoundingMode.HALF_EVEN);
    }
}
