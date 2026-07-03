package com.loanmanagement.system.domains.notification.repositories;

import com.loanmanagement.system.domains.customer.enums.CustomerSegment;
import com.loanmanagement.system.domains.notification.entities.NotificationRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NotificationRuleRepository extends JpaRepository<NotificationRule, Long> {

    @Query("""
        SELECT r FROM NotificationRule r 
        WHERE r.active = true 
        AND r.targetTemplateCode = :templateCode 
        AND (r.targetSegment IS NULL OR r.targetSegment = :segment) 
        AND (r.targetProductName IS NULL OR r.targetProductName = :productName)
        ORDER BY r.priority DESC
    """)
    List<NotificationRule> findApplicableRules(
            @Param("templateCode") String templateCode,
            @Param("segment") CustomerSegment segment,
            @Param("productName") String productName
    );
}
