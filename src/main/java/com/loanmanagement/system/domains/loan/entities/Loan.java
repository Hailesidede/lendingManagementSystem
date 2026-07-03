package com.loanmanagement.system.domains.loan.entities;

import com.loanmanagement.system.domains.customer.entities.Customer;
import com.loanmanagement.system.domains.loan.enums.LoanStatus;
import com.loanmanagement.system.domains.products.entities.LoanProduct;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "loans")
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Loan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, updatable = false, unique = true)
    private UUID loanExternalId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private LoanProduct product;

    @NotNull
    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal principalAmount;

    @NotNull
    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal outstandingBalance;

    // Billing Cycle Configuration
    @Column(nullable = false)
    private boolean isConsolidatedBilling;

    private Integer consolidatedBillingDay; // e.g., 1st of every month

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private LoanStatus status;

    @OneToMany(mappedBy = "loan", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<LoanInstallment> installments = new ArrayList<>();

    @Version
    private Long version;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        if (this.loanExternalId == null) {
            this.loanExternalId = UUID.randomUUID();
        }
        if (this.status == null) {
            this.status = LoanStatus.OPEN;
        }
    }

    public void addInstallment(LoanInstallment installment) {
        installments.add(installment);
        installment.setLoan(this);
    }
}
