package com.loanmanagement.system.domain.loan;

import com.loanmanagement.system.config.kafka.LoanEventPublisher;
import com.loanmanagement.system.domains.customer.entities.Customer;
import com.loanmanagement.system.domains.loan.entities.Loan;
import com.loanmanagement.system.domains.loan.entities.LoanInstallment;
import com.loanmanagement.system.domains.loan.enums.InstallmentStatus;
import com.loanmanagement.system.domains.loan.enums.LoanStatus;
import com.loanmanagement.system.domains.loan.jobs.LoanSweepProcessor;
import com.loanmanagement.system.domains.loan.repositories.LoanInstallmentRepository;
import com.loanmanagement.system.domains.loan.repositories.LoanRepository;
import com.loanmanagement.system.domains.products.entities.LoanProduct;
import com.loanmanagement.system.domains.products.enums.FeeCalculationType;
import com.loanmanagement.system.domains.products.enums.FeeTrigger;
import com.loanmanagement.system.domains.products.vo.ProductFee;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LoanSweepProcessorTest {

    @Mock
    private LoanInstallmentRepository installmentRepository;
    @Mock
    private LoanRepository loanRepository;
    @Mock
    private LoanEventPublisher eventPublisher;

    @InjectMocks
    private LoanSweepProcessor sweepProcessor;

    private LoanInstallment installment;
    private Loan loan;


    @BeforeEach
    void setUp() {
        Customer customer = Customer.builder().customerExternalId(UUID.randomUUID()).build();

        // Product with a Late Fee applied exactly 3 days after due date
        LoanProduct product = LoanProduct.builder()
                .fees(List.of(
                        new ProductFee("Late Penalty", FeeTrigger.LATE_PAYMENT, FeeCalculationType.FIXED_AMOUNT, new
                                BigDecimal("500.00"), 3)
                )).build();

        loan = Loan.builder()
                .loanExternalId(UUID.randomUUID())
                .customer(customer)
                .product(product)
                .principalAmount(new BigDecimal("10000.00"))
                .status(LoanStatus.OPEN)
                .build();

        installment = LoanInstallment.builder()
                .loan(loan)
                .dueDate(LocalDate.now().minusDays(3)) // Exactly 3 days overdue
                .amountDue(new BigDecimal("2000.00"))
                .accumulatedFees(BigDecimal.ZERO)
                .status(InstallmentStatus.PENDING)
                .build();
    }

    @Test
    @DisplayName("Should apply late fee and trigger Kafka event exactly on grace period expiration")
    void shouldApplyLateFeeOnGraceDay() {
        // Arrange
        when(installmentRepository.findById(1L)).thenReturn(Optional.of(installment));
        LocalDate processingDate = LocalDate.now(); // 3 days after due date

        // Act
        sweepProcessor.processOverdueInstallment(1L, processingDate);

        // Assert
        verify(installmentRepository).save(installment);
        verify(loanRepository).save(loan);

        // Fee should be applied
        assertEquals(new BigDecimal("500.00"), installment.getAccumulatedFees());
        assertEquals(InstallmentStatus.OVERDUE, installment.getStatus());
        assertEquals(LoanStatus.OVERDUE, loan.getStatus());

        // Event should be published because a fee was newly applied
        verify(eventPublisher).publishOverdueEvent(any(UUID.class), any(UUID.class), eq(new BigDecimal("2500.00")));
    }

    @Test
    @DisplayName("Should NOT apply late fee multiple times (Idempotency Check)")
    void shouldNotApplyLateFeeOnDayFour() {
        // Arrange
        // Simulate day 4 (grace period was 3)
        installment.setDueDate(LocalDate.now().minusDays(4));
        installment.setStatus(InstallmentStatus.OVERDUE);
        installment.setAccumulatedFees(new BigDecimal("500.00")); // Fee was already applied yesterday
        loan.setStatus(LoanStatus.OVERDUE);

        when(installmentRepository.findById(1L)).thenReturn(Optional.of(installment));
        LocalDate processingDate = LocalDate.now();

        // Act
        sweepProcessor.processOverdueInstallment(1L, processingDate);

        // Assert
        // Fees should remain at 500 (not compounded)
        assertEquals(new BigDecimal("500.00"), installment.getAccumulatedFees());

        // Important: Kafka event should NOT fire again today to avoid spamming the customer
        verify(eventPublisher, never()).publishOverdueEvent(any(), any(), any());
    }
}
