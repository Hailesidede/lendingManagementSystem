package com.loanmanagement.system.core.events;

import java.util.UUID;

public record CustomerRegisteredEvent(
        UUID customerExternalId,
        String email,
        String phoneNumber
) {
}
