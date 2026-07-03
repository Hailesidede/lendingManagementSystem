package com.loanmanagement.system.domains.customer.entities;

import com.fasterxml.jackson.databind.annotation.EnumNaming;
import com.loanmanagement.system.domains.customer.enums.CustomerSegment;
import com.loanmanagement.system.domains.customer.enums.CustomerStatus;
import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "customers")
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Customer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, updatable = false, unique = true)
    private UUID customerExternalId;

    @NotBlank(message = "First name is mandatory")
    @Column(nullable = false, length = 50)
    private String firstName;

    @NotBlank(message = "Last name is mandatory")
    @Column(nullable = false, length = 50)
    private String lastName;

    @Email(message = "Invalid email formatting")
    @Column(unique = true, nullable = false, length = 100)
    private String email;

    @NotBlank(message = "Phone number is mandatory")
    @Column(unique = true, nullable = false, length = 20)
    private String phoneNumber;

    @NotBlank(message = "National ID / Identification Document is required")
    @Column(unique = true, nullable = false, length = 50)
    private String nationalId;

    // Financial History & Risk Profile
    @Column(nullable = false)
    private Integer creditScore;

    @NotNull(message = "Total loan limit is required")
    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal totalLoanLimit;

    @NotNull(message = "Available loan limit is required")
    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal availableLoanLimit;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CustomerStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "customer_segment")
    private CustomerSegment customerSegment;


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
        if (this.customerExternalId == null) {
            this.customerExternalId = UUID.randomUUID();
        }
        if (this.status == null) {
            this.status = CustomerStatus.ACTIVE;
        }
    }

    public boolean hasSufficientLimit(BigDecimal amount) {
        return this.status == CustomerStatus.ACTIVE && this.availableLoanLimit.compareTo(amount) >= 0;
    }

    public void deductLimit(BigDecimal amount) {
        if (this.status != CustomerStatus.ACTIVE) {
            throw new IllegalStateException("Cannot deduct limit: Customer account is not active.");
        }
        if (!hasSufficientLimit(amount)) {
            throw new IllegalStateException("Insufficient credit limit allocation available.");
        }
        this.availableLoanLimit = this.availableLoanLimit.subtract(amount);
    }

    public void restoreLimit(BigDecimal amount) {
        this.availableLoanLimit = this.availableLoanLimit.add(amount);
        if (this.availableLoanLimit.compareTo(this.totalLoanLimit) > 0) {
            this.availableLoanLimit = this.totalLoanLimit;
        }

    }
}
