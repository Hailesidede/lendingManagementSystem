package com.loanmanagement.system.domains.loan.jobs;


import com.loanmanagement.system.domains.loan.enums.InstallmentStatus;
import com.loanmanagement.system.domains.loan.enums.LoanStatus;
import com.loanmanagement.system.domains.loan.entities.Loan;
import com.loanmanagement.system.domains.loan.entities.LoanInstallment;
import com.loanmanagement.system.domains.loan.repositories.LoanInstallmentRepository;
import com.loanmanagement.system.domains.loan.repositories.LoanRepository;
import com.loanmanagement.system.config.kafka.LoanEventPublisher;
import com.loanmanagement.system.domains.products.enums.FeeTrigger;
import com.loanmanagement.system.domains.products.vo.ProductFee;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class LoanSweepProcessor {

    private final LoanInstallmentRepository installmentRepository;
    private final LoanRepository loanRepository;
    private final LoanEventPublisher eventPublisher;


    /**
     * REQUIRES_NEW ensures that if this specific installment fails (e.g., locking issue),
     * it rolls back ONLY this installment, allowing the rest of the batch to continue.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void processOverdueInstallment(Long installmentId, LocalDate today) {
        LoanInstallment installment = installmentRepository.findById(installmentId)
                .orElseThrow(() -> new IllegalStateException("Installment missing during sweep: " + installmentId));

        long daysLate = ChronoUnit.DAYS.between(installment.getDueDate(), today);
        Loan loan = installment.getLoan();

        // 1. Evaluate Dynamic Fees[cite: 1]
        BigDecimal newlyAppliedFees = calculateApplicableFees(loan, installment, daysLate);

        if (newlyAppliedFees.compareTo(BigDecimal.ZERO) > 0) {
            installment.setAccumulatedFees(installment.getAccumulatedFees().add(newlyAppliedFees));
            log.info("Applied late fees of {} to Installment ID {}", newlyAppliedFees, installmentId);
        }

        // 2. Update Installment State
        boolean stateChanged = false;
        if (installment.getStatus() != InstallmentStatus.OVERDUE) {
            installment.setStatus(InstallmentStatus.OVERDUE);
            stateChanged = true;
        }

        // 3. Update Parent Loan State
        if (loan.getStatus() == LoanStatus.OPEN) {
            loan.setStatus(LoanStatus.OVERDUE);
            loanRepository.save(loan);
        }

        installmentRepository.save(installment);

        // 4. Trigger Event for Notification Module via Kafka Port[cite: 1]
        // We only trigger the event if the state just transitioned to OVERDUE today,
        // OR if a new fee was applied today, to avoid spamming the customer every single day.
        if (stateChanged || newlyAppliedFees.compareTo(BigDecimal.ZERO) > 0) {
            eventPublisher.publishOverdueEvent(
                    loan.getCustomer().getCustomerExternalId(),
                    loan.getLoanExternalId(),
                    installment.getAmountDue().add(installment.getAccumulatedFees())
            );
        }
    }

    private BigDecimal calculateApplicableFees(Loan loan, LoanInstallment installment, long daysLate) {
        BigDecimal totalNewFees = BigDecimal.ZERO;

        for (ProductFee fee : loan.getProduct().getFees()) {
            if (fee.getFeeTrigger() == FeeTrigger.LATE_PAYMENT) {
                // Enterprise Idempotency: We apply the fee EXACTLY on the grace day expiration.
                // This prevents the fee from being applied infinitely every time the cron job runs.
                if (daysLate == fee.getApplicationGraceDays()) {
                    BigDecimal calculatedFee = calculateFeeAmount(fee, loan, installment);
                    totalNewFees = totalNewFees.add(calculatedFee);
                }
            } else if (fee.getFeeTrigger() == FeeTrigger.DAILY_ACCRUAL) {
                // Daily fees accrue every single day after the grace period
                if (daysLate >= fee.getApplicationGraceDays()) {
                    BigDecimal dailyFee = calculateFeeAmount(fee, loan, installment);
                    totalNewFees = totalNewFees.add(dailyFee);
                }
            }
        }
        return totalNewFees;
    }

    private BigDecimal calculateFeeAmount(ProductFee fee, Loan loan, LoanInstallment installment) {
        return switch (fee.getCalculationType()) {
            case FIXED_AMOUNT -> fee.getAmount();
            case PERCENTAGE -> loan.getPrincipalAmount()
                    .multiply(fee.getAmount().divide(new BigDecimal("100"), 4, RoundingMode.HALF_EVEN));
        };
    }
}
