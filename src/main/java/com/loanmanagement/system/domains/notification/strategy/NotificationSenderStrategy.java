package com.loanmanagement.system.domains.notification.strategy;

import com.loanmanagement.system.domains.notification.enums.CommunicationChannel;

public interface NotificationSenderStrategy {
    boolean supports(CommunicationChannel channel);

    void send(String recipientAddress, String subject, String content);
}
