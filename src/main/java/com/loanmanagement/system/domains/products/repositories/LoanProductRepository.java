package com.loanmanagement.system.domains.products.repositories;

import com.loanmanagement.system.domains.products.entities.LoanProduct;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface LoanProductRepository extends JpaRepository<LoanProduct, Long> {

    Optional<LoanProduct> findByProductExternalId(UUID externalId);
    boolean existsByNameIgnoreCase(String name);
}
