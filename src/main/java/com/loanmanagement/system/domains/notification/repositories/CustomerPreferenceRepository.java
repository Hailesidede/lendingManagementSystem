package com.loanmanagement.system.domains.notification.repositories;

import com.loanmanagement.system.domains.notification.entities.CustomerPreference;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface CustomerPreferenceRepository extends JpaRepository<CustomerPreference, Long> {

    Optional<CustomerPreference> findByCustomerExternalId(UUID externalCustomerId);
}
