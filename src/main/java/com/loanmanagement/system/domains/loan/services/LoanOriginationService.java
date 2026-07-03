package com.loanmanagement.system.domains.loan.services;

import com.loanmanagement.system.core.exceptions.BusinessRuleException;
import com.loanmanagement.system.domains.customer.entities.Customer;
import com.loanmanagement.system.domains.customer.services.CustomerService;
import com.loanmanagement.system.domains.loan.dtos.InstallmentScheduleDto;
import com.loanmanagement.system.domains.loan.dtos.LoanOriginationRequest;
import com.loanmanagement.system.domains.loan.dtos.LoanOriginationResponse;
import com.loanmanagement.system.domains.loan.entities.Loan;
import com.loanmanagement.system.domains.loan.entities.LoanInstallment;
import com.loanmanagement.system.domains.loan.enums.InstallmentStatus;
import com.loanmanagement.system.domains.loan.enums.LoanStatus;
import com.loanmanagement.system.domains.loan.repositories.LoanRepository;
import com.loanmanagement.system.domains.loan.utils.FinancialMathUtils;
import com.loanmanagement.system.domains.products.entities.LoanProduct;
import com.loanmanagement.system.domains.products.enums.TenureType;
import com.loanmanagement.system.domains.products.services.LoanProductService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class LoanOriginationService {

    private final LoanRepository loanRepository;
    private final CustomerService customerService;
    private final LoanProductService productService;


    @Transactional
    public LoanOriginationResponse originateLoan(LoanOriginationRequest request) {
        log.info("Initiating loan origination for Customer: {}, Product: {}", request.customerId(), request.productId());

        // 1. Fetch & Validate Aggregate Roots
        Customer customer = customerService.getCustomerEntity(request.customerId());
        LoanProduct product = productService.getProductEntity(request.productId());

        validateOriginationRules(request, customer, product);

        // 2. Compute Financials
        BigDecimal totalInterest = FinancialMathUtils.calculateTotalInterest(request.requestedPrincipal(), product.getInterestRatePercentage());
        BigDecimal totalRepayment = request.requestedPrincipal().add(totalInterest);

        // 3. Generate Schedule (The Core Math Engine)
        List<LoanInstallment> schedule = generateSchedule(request, product, totalRepayment, totalInterest);

        // 4. Construct the Ledger Entity
        Loan loan = Loan.builder()
                .loanExternalId(UUID.randomUUID())
                .customer(customer)
                .product(product)
                .principalAmount(request.requestedPrincipal())
                .outstandingBalance(totalRepayment)
                .isConsolidatedBilling(request.isConsolidatedBilling())
                .consolidatedBillingDay(request.consolidatedBillingDay())
                .status(LoanStatus.OPEN)
                .build();

        schedule.forEach(loan::addInstallment);

        // 5. Deduct Customer Limit (Risk Validation)
        customer.deductLimit(request.requestedPrincipal());

        // 6. Persist Atomically
        Loan savedLoan = loanRepository.save(loan);
        log.info("Successfully originated Loan ID: {} for Customer: {}", savedLoan.getLoanExternalId(), customer.getCustomerExternalId());

        return mapToResponse(savedLoan, totalRepayment);
    }

    private void validateOriginationRules(LoanOriginationRequest request, Customer customer, LoanProduct product) {
        if (!customer.hasSufficientLimit(request.requestedPrincipal())) {
            throw new BusinessRuleException("Customer does not have sufficient available credit limit.");
        }
        if (request.requestedPrincipal().compareTo(product.getMinPrincipalAmount()) < 0 ||
                request.requestedPrincipal().compareTo(product.getMaxPrincipalAmount()) > 0) {
            throw new BusinessRuleException("Requested principal falls outside product bounds.");
        }
        if (request.isConsolidatedBilling() && request.consolidatedBillingDay() == null) {
            throw new BusinessRuleException("Consolidated billing requires a specified billing day.");
        }
    }

    private List<LoanInstallment> generateSchedule(LoanOriginationRequest request, LoanProduct product, BigDecimal totalRepayment, BigDecimal totalInterest) {
        List<LoanInstallment> installments = new ArrayList<>();
        LocalDate today = LocalDate.now();

        BigDecimal standardInstallmentAmount = FinancialMathUtils.divideEqually(totalRepayment, request.numberOfInstallments());
        BigDecimal remainder = totalRepayment.subtract(standardInstallmentAmount.multiply(BigDecimal.valueOf(request.numberOfInstallments())));

        LocalDate nextDueDate = today;

        for (int i = 1; i <= request.numberOfInstallments(); i++) {

            // Step A: Calculate the natural due date based on product tenure type
            if (product.getTenureType() == TenureType.DAYS) {
                // E.g., 30-day loan divided into 2 installments = 15 days per period
                int daysPerPeriod = product.getTenureDuration() / request.numberOfInstallments();
                nextDueDate = nextDueDate.plusDays(daysPerPeriod);
            } else {
                // E.g., 6-month loan divided into 6 installments = 1 month per period
                int monthsPerPeriod = product.getTenureDuration() / request.numberOfInstallments();
                nextDueDate = nextDueDate.plusMonths(monthsPerPeriod);
            }

            // Step B: Apply Consolidated Billing Date Shift
            if (request.isConsolidatedBilling()) {
                nextDueDate = FinancialMathUtils.resolveSafeBillingDate(nextDueDate, request.consolidatedBillingDay());

                // Edge case: If snapping to the consolidated day brings the due date too close to today (e.g., less than 15 days),
                // we push it to the next month to ensure a fair grace period for the first installment.
                if (i == 1 && ChronoUnit.DAYS.between(today, nextDueDate) < 15) {
                    nextDueDate = nextDueDate.plusMonths(1);
                    nextDueDate = FinancialMathUtils.resolveSafeBillingDate(nextDueDate, request.consolidatedBillingDay());
                }
            }

            // Step C: Handle First Period Proration (Advanced logic for shifting dates)
            BigDecimal finalAmountDue = standardInstallmentAmount;

            if (i == 1 && request.isConsolidatedBilling()) {
                long actualDaysToFirstPayment = ChronoUnit.DAYS.between(today, nextDueDate);
                long standardDays = (product.getTenureType() == TenureType.DAYS)
                        ? product.getTenureDuration() / request.numberOfInstallments()
                        : 30L;

                long offsetDays = actualDaysToFirstPayment - standardDays;

                if (offsetDays > 0) {
                    // Total tenure days estimate
                    int totalDays = product.getTenureType() == TenureType.DAYS ? product.getTenureDuration() : product.getTenureDuration() * 30;
                    BigDecimal dailyInterest = FinancialMathUtils.calculateDailyInterest(totalInterest, totalDays);
                    BigDecimal proratedAdjustment = dailyInterest.multiply(BigDecimal.valueOf(offsetDays));
                    finalAmountDue = finalAmountDue.add(proratedAdjustment);
                }
            }

            // Step D: Add rounding remainder to the final installment
            if (i == request.numberOfInstallments()) {
                finalAmountDue = finalAmountDue.add(remainder);
            }

            installments.add(LoanInstallment.builder()
                    .installmentNumber(i)
                    .dueDate(nextDueDate)
                    .amountDue(finalAmountDue)
                    .amountPaid(BigDecimal.ZERO)
                    .accumulatedFees(BigDecimal.ZERO)
                    .status(InstallmentStatus.PENDING)
                    .build());
        }

        return installments;
    }

    private LoanOriginationResponse mapToResponse(Loan loan, BigDecimal totalRepayment) {
        List<InstallmentScheduleDto> scheduleDtos = loan.getInstallments().stream()
                .map(i -> new InstallmentScheduleDto(i.getInstallmentNumber(), i.getDueDate(), i.getAmountDue()))
                .toList();

        return new LoanOriginationResponse(
                loan.getLoanExternalId(),
                loan.getStatus().name(),
                loan.getPrincipalAmount(),
                totalRepayment,
                scheduleDtos
        );
    }
}
