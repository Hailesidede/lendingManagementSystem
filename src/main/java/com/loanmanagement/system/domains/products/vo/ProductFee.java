package com.loanmanagement.system.domains.products.vo;

import com.loanmanagement.system.domains.products.enums.FeeCalculationType;
import com.loanmanagement.system.domains.products.enums.FeeTrigger;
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
public class ProductFee {

    @Column(nullable = false, length = 50)
    private String feeName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private FeeTrigger feeTrigger;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private FeeCalculationType calculationType;

    @Column(nullable = false, precision = 18, scale = 4)
    private BigDecimal amount;

    @Column(nullable = false)
    private Integer applicationGraceDays;
}
