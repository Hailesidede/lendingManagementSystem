package com.loanmanagement.system.domains.products.vo;

import com.loanmanagement.system.domains.products.enums.FeeCalculationType;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.*;

import java.math.BigDecimal;

@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FeeConfiguration {
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private FeeCalculationType feeType;

    @Column(nullable = false, precision = 18, scale = 4)
    private BigDecimal amount;
}
