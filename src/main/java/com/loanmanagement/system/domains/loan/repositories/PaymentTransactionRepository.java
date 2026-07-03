package com.loanmanagement.system.domains.loan.repositories;

import com.loanmanagement.system.domains.loan.entities.PaymentTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, Long> {
    boolean existsByGatewayReceiptNumber(String gatewayReceiptNumber);
}
