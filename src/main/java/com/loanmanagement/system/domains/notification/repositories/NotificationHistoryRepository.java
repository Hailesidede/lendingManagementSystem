package com.loanmanagement.system.domains.notification.repositories;

import com.loanmanagement.system.domains.notification.entities.NotificationHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface NotificationHistoryRepository extends JpaRepository<NotificationHistory, Long> {
    List<NotificationHistory> findByCustomerExternalId(UUID customerExternalId);
}
