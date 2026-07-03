package com.loanmanagement.system.domains.notification.dtos;

import com.loanmanagement.system.domains.notification.enums.CommunicationChannel;

import java.util.UUID;

public record PreferenceResponse(
        UUID customerId,
        CommunicationChannel primaryChannel,
        Boolean emailEnabled,
        Boolean smsEnabled,
        Boolean pushEnabled
) {
}
