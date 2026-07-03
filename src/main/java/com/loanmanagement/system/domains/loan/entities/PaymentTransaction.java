package com.loanmanagement.system.domains.loan.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "payment_transactions")
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, updatable = false, unique = true)
    private UUID transactionExternalId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "loan_id", nullable = false)
    private Loan loan;

    // e.g., "MPESA-Receipt-QWE123RTY", guarantees we don't process the webhook twice
    @Column(nullable = false, unique = true, length = 100)
    private String gatewayReceiptNumber;

    @NotNull
    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal paymentAmount;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime processedAt;

    @PrePersist
    protected void onCreate() {
        if (this.transactionExternalId == null) {
            this.transactionExternalId = UUID.randomUUID();
        }
    }
}
