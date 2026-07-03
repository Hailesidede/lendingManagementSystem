package com.loanmanagement.system.domains.notification.services;

import com.loanmanagement.system.core.exceptions.BusinessRuleException;
import com.loanmanagement.system.domains.notification.dtos.NotificationTemplateRequest;
import com.loanmanagement.system.domains.notification.dtos.NotificationTemplateResponse;
import com.loanmanagement.system.domains.notification.entities.NotificationTemplate;
import com.loanmanagement.system.domains.notification.repositories.NotificationTemplateRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationTemplateService {

    private final NotificationTemplateRepository templateRepository;


    @Transactional
    public NotificationTemplateResponse createTemplate(NotificationTemplateRequest request) {
        log.info("Creating new notification template with code: {}", request.templateCode());

        // Defensive check to prevent database unique constraint violations
        if (templateRepository.findByTemplateCode(request.templateCode()).isPresent()) {
            throw new BusinessRuleException("A template with code '" + request.templateCode() + "' already exists.");
        }

        NotificationTemplate template = NotificationTemplate.builder()
                .templateCode(request.templateCode())
                .subject(request.subject())
                .bodyTemplate(request.bodyTemplate())
                .build();

        NotificationTemplate savedTemplate = templateRepository.save(template);
        log.info("Successfully created notification template: {}", savedTemplate.getTemplateCode());

        return new NotificationTemplateResponse(
                savedTemplate.getId(),
                savedTemplate.getTemplateCode(),
                savedTemplate.getSubject(),
                savedTemplate.getBodyTemplate()
        );
    }
}
