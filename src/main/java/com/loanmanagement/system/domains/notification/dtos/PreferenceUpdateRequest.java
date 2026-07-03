package com.loanmanagement.system.domains.notification.dtos;

import com.loanmanagement.system.domains.notification.enums.CommunicationChannel;
import jakarta.validation.constraints.NotNull;

public record PreferenceUpdateRequest(
        @NotNull CommunicationChannel primaryChannel,
        @NotNull Boolean emailEnabled,
        @NotNull Boolean smsEnabled,
        @NotNull Boolean pushEnabled
) {
}
