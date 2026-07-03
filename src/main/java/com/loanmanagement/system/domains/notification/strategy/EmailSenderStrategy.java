package com.loanmanagement.system.domains.notification.strategy;

import com.loanmanagement.system.domains.notification.enums.CommunicationChannel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class EmailSenderStrategy implements  NotificationSenderStrategy{

    private final JavaMailSender mailSender;


    @Override
    public boolean supports(CommunicationChannel channel) {
        return channel == CommunicationChannel.EMAIL;
    }

    @Override
    public void send(String recipientAddress, String subject, String content) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(recipientAddress);
        message.setSubject(subject);
        message.setText(content);
        mailSender.send(message);
        log.info("Email dispatched successfully to {}", recipientAddress);
    }
}
