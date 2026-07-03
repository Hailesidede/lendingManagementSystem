package com.loanmanagement.system.domains.products.entities;

import com.loanmanagement.system.domains.products.enums.ProductStatus;
import com.loanmanagement.system.domains.products.enums.TenureType;
import com.loanmanagement.system.domains.products.vo.FeeConfiguration;
import com.loanmanagement.system.domains.products.vo.ProductFee;
import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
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
@Table(name = "loan_products")
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LoanProduct {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, updatable = false, unique = true)
    private UUID productExternalId;

    @NotBlank(message = "Product name is mandatory")
    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Column(length = 500)
    private String description;

    // Principal Constraints
    @NotNull
    @Min(1)
    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal minPrincipalAmount;

    @NotNull
    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal maxPrincipalAmount;

    // Tenure Configuration[cite: 1]
    @NotNull
    @Min(1)
    @Column(nullable = false)
    private Integer tenureDuration;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private TenureType tenureType;

    @NotNull
    @Column(nullable = false, precision = 18, scale = 4)
    private BigDecimal interestRatePercentage;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "loan_product_fees",
            joinColumns = @JoinColumn(name = "product_id")
    )
    @Builder.Default
    private List<ProductFee> fees = new ArrayList<>();

    @NotNull
    @Min(0)
    @Column(nullable = false)
    private Integer gracePeriodDays;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ProductStatus status;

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
        if (this.productExternalId == null) {
            this.productExternalId = UUID.randomUUID();
        }
        if (this.status == null) {
            this.status = ProductStatus.ACTIVE;
        }
    }
}
