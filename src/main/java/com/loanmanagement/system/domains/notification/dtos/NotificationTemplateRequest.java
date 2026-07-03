package com.loanmanagement.system.domains.notification.dtos;

import jakarta.validation.constraints.NotBlank;

public record NotificationTemplateRequest(
        @NotBlank(message = "Template code is mandatory (e.g., OVERDUE_ALERT_TEMPLATE)")
        String templateCode,

        @NotBlank(message = "Subject is mandatory")
        String subject,

        @NotBlank(message = "Body template is mandatory. Use {variableName} for dynamic substitution.")
        String bodyTemplate
) {
}
