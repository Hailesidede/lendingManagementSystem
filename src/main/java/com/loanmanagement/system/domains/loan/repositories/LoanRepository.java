package com.loanmanagement.system.domains.loan.repositories;

import com.loanmanagement.system.domains.loan.enums.LoanStatus;
import com.loanmanagement.system.domains.loan.entities.Loan;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LoanRepository extends JpaRepository<Loan, Long> {
    Optional<Loan> findByLoanExternalId(UUID loanExternalId);

    // Useful for fetching a customer's active loans
    List<Loan> findByCustomer_CustomerExternalIdAndStatus(UUID customerExternalId, LoanStatus status);
}
