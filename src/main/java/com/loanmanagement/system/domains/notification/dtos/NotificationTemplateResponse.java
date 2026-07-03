package com.loanmanagement.system.domains.notification.dtos;

public record NotificationTemplateResponse(
        Long id,
        String templateCode,
        String subject,
        String bodyTemplate
) {
}
