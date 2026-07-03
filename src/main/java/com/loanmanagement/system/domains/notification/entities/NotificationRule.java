package com.loanmanagement.system.domains.notification.entities;

import com.loanmanagement.system.domains.customer.enums.CustomerSegment;
import com.loanmanagement.system.domains.notification.enums.CommunicationChannel;
import jakarta.persistence.*;
import lombok.*;

import java.util.Set;

@Entity
@Table(name = "notification_rules")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificationRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String targetTemplateCode;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private CustomerSegment targetSegment;

    @Column(length = 100)
    private String targetProductName;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "notification_rule_channels", joinColumns = @JoinColumn(name = "rule_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "channel", nullable = false)
    private Set<CommunicationChannel> enforcedChannels;

    @Column(nullable = false)
    private Integer priority;

    @Column(nullable = false)
    private boolean active;
}
