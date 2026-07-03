package com.loanmanagement.system.domains.customer.repositories;

import com.loanmanagement.system.domains.customer.entities.Customer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface CustomerRepository extends JpaRepository<Customer, Long> {
    Optional<Customer> findByEmail(String email);
    Optional<Customer> findByPhoneNumber(String phoneNumber);
    Optional<Customer> findByNationalId(String nationalId);
    Optional<Customer> findByCustomerExternalId(UUID customerExternalId);
}
