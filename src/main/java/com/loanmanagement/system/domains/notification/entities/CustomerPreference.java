package com.loanmanagement.system.domains.notification.entities;

import com.loanmanagement.system.domains.notification.enums.CommunicationChannel;
import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table(name = "customer_preferences")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CustomerPreference {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, updatable = false)
    private UUID customerExternalId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CommunicationChannel primaryChannel;

    @Column(nullable = false)
    private boolean emailEnabled;

    @Column(nullable = false)
    private boolean smsEnabled;

    @Column(nullable = false)
    private boolean pushEnabled;

    // Default preferences if none exist
    public static CustomerPreference defaultPreferences(UUID customerId) {
        return CustomerPreference.builder()
                .customerExternalId(customerId)
                .primaryChannel(CommunicationChannel.EMAIL)
                .emailEnabled(true)
                .smsEnabled(true)
                .pushEnabled(true)
                .build();
    }
}
