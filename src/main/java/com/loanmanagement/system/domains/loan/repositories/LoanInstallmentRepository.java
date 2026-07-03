package com.loanmanagement.system.domains.loan.repositories;

import com.loanmanagement.system.domains.loan.enums.InstallmentStatus;
import com.loanmanagement.system.domains.loan.entities.LoanInstallment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface LoanInstallmentRepository extends JpaRepository<LoanInstallment, Long> {
    Page<LoanInstallment> findByDueDateBeforeAndStatusIn(
            LocalDate date,
            List<InstallmentStatus> statuses,
            Pageable pageable
    );

    // Useful for fetching a specific loan's schedule
    List<LoanInstallment> findByLoan_LoanExternalIdOrderByInstallmentNumberAsc(UUID loanExternalId);
}
