package com.loanmanagement.system.domains.loan.services;

import com.loanmanagement.system.config.kafka.LoanEventPublisher;
import com.loanmanagement.system.core.exceptions.BusinessRuleException;
import com.loanmanagement.system.domains.customer.entities.Customer;
import com.loanmanagement.system.domains.loan.dtos.RepaymentRequest;
import com.loanmanagement.system.domains.loan.dtos.RepaymentResponse;
import com.loanmanagement.system.domains.loan.entities.Loan;
import com.loanmanagement.system.domains.loan.entities.LoanInstallment;
import com.loanmanagement.system.domains.loan.entities.PaymentTransaction;
import com.loanmanagement.system.domains.loan.enums.InstallmentStatus;
import com.loanmanagement.system.domains.loan.enums.LoanStatus;
import com.loanmanagement.system.domains.loan.repositories.LoanRepository;
import com.loanmanagement.system.domains.loan.repositories.PaymentTransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class RepaymentIngestionService {

    private final LoanRepository loanRepository;
    private final PaymentTransactionRepository transactionRepository;
    private final LoanEventPublisher eventPublisher;


    @Transactional(isolation = Isolation.SERIALIZABLE)
    public RepaymentResponse processRepayment(RepaymentRequest request) {

        // 1. Idempotency Check
        if (transactionRepository.existsByGatewayReceiptNumber(request.gatewayReceiptNumber())) {
            throw new BusinessRuleException("Transaction already processed: " + request.gatewayReceiptNumber());
        }

        // 2. Fetch Aggregate Root
        Loan loan = loanRepository.findByLoanExternalId(request.loanId())
                .orElseThrow(() -> new BusinessRuleException("Loan not found."));

        if (loan.getStatus() == LoanStatus.CLOSED || loan.getStatus() == LoanStatus.WRITTEN_OFF) {
            throw new BusinessRuleException("Cannot process repayment. Loan is in terminal state: " + loan.getStatus());
        }

        // 3. The Payment Waterfall Cascade
        BigDecimal remainingFunds = request.amount();

        List<LoanInstallment> activeInstallments = loan.getInstallments().stream()
                .filter(i -> i.getStatus() != InstallmentStatus.PAID)
                .sorted(Comparator.comparing(LoanInstallment::getInstallmentNumber))
                .toList();

        for (LoanInstallment installment : activeInstallments) {
            if (remainingFunds.compareTo(BigDecimal.ZERO) <= 0) break;

            BigDecimal installmentTotalOwed = installment.getAmountDue()
                    .add(installment.getAccumulatedFees())
                    .subtract(installment.getAmountPaid());

            if (remainingFunds.compareTo(installmentTotalOwed) >= 0) {
                // Fully pays off this installment
                installment.setAmountPaid(installment.getAmountPaid().add(installmentTotalOwed));
                installment.setStatus(InstallmentStatus.PAID);
                remainingFunds = remainingFunds.subtract(installmentTotalOwed);
            } else {
                // Partially pays this installment
                installment.setAmountPaid(installment.getAmountPaid().add(remainingFunds));
                installment.setStatus(InstallmentStatus.PARTIALLY_PAID);
                remainingFunds = BigDecimal.ZERO;
            }
        }

        // 4. Update Master Ledger Balance
        BigDecimal amountApplied = request.amount().subtract(remainingFunds);
        loan.setOutstandingBalance(loan.getOutstandingBalance().subtract(amountApplied));

        // 5. State Machine Evolution
        if (loan.getOutstandingBalance().compareTo(BigDecimal.ZERO) <= 0) {
            loan.setStatus(LoanStatus.CLOSED);

            // Restore customer limit upon successful completion of the credit cycle
            Customer customer = loan.getCustomer();
            customer.restoreLimit(loan.getPrincipalAmount());
            log.info("Loan fully repaid. Restored principal {} to customer {} limit.",
                    loan.getPrincipalAmount(), customer.getCustomerExternalId());
        } else if (loan.getStatus() == LoanStatus.OVERDUE) {
            // Re-evaluate if the loan is still overdue after this payment
            boolean hasOverdue = loan.getInstallments().stream()
                    .anyMatch(i -> i.getStatus() == InstallmentStatus.OVERDUE);
            if (!hasOverdue) {
                // loan.setStatus(LoanStatus.OPEN); // Returns to good standing
            }
        }

        // 6. Persist Audit Record
        PaymentTransaction transaction = PaymentTransaction.builder()
                .loan(loan)
                .gatewayReceiptNumber(request.gatewayReceiptNumber())
                .paymentAmount(request.amount())
                .build();

        transactionRepository.save(transaction);
        loanRepository.save(loan);

        // 7. Trigger Asynchronous Notification
        eventPublisher.publishPaymentReceivedEvent(
                loan.getCustomer().getCustomerExternalId(),
                loan.getLoanExternalId(),
                request.amount(),
                loan.getOutstandingBalance()
        );

        return new RepaymentResponse(
                transaction.getTransactionExternalId(),
                loan.getLoanExternalId(),
                amountApplied,
                loan.getOutstandingBalance(),
                loan.getStatus().name(),
                transaction.getProcessedAt()
        );
    }
}
