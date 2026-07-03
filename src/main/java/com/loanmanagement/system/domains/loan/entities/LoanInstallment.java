package com.loanmanagement.system.domains.loan.entities;

import com.loanmanagement.system.domains.loan.enums.InstallmentStatus;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "loan_installments")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LoanInstallment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "loan_id", nullable = false)
    private Loan loan;

    @NotNull
    @Column(nullable = false)
    private Integer installmentNumber;

    @NotNull
    @Column(nullable = false)
    private LocalDate dueDate;

    @NotNull
    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal amountDue;

    @NotNull
    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal amountPaid;

    @NotNull
    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal accumulatedFees;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private InstallmentStatus status;

    @Version
    private Long version;
}
