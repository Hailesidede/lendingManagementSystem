package com.loanmanagement.system.domains.notification.strategy;

import com.loanmanagement.system.domains.notification.enums.CommunicationChannel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestTemplate;

@Slf4j
@Component
public class SmsSenderStrategy implements  NotificationSenderStrategy{

    private final RestClient restClient;
    private final String smsGatewayUrl;
    private final String apiKey;
    private final String senderId;

    public SmsSenderStrategy(
            RestClient restClient,
            @Value("${sms.gateway.url:https://api.sandbox.africastalking.com/version1/messaging}") String smsGatewayUrl,
            @Value("${sms.gateway.api-key:dummy-key}") String apiKey,
            @Value("${sms.gateway.sender-id:LENDINGAPP}") String senderId) {
        this.restClient = restClient;
        this.smsGatewayUrl = smsGatewayUrl;
        this.apiKey = apiKey;
        this.senderId = senderId;
    }


    @Override
    public boolean supports(CommunicationChannel channel) {
        return channel == CommunicationChannel.SMS;
    }

    @Override
    public void send(String recipientAddress, String subject, String content) {
        log.info("Executing external SMS API call via RestClient to {}", recipientAddress);

        String requestBody = String.format("username=sandbox&to=%s&message=%s&from=%s",
                recipientAddress, content, senderId);

        try {
            ResponseEntity<String> response = restClient.post()
                    .uri(smsGatewayUrl)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .header("apiKey", apiKey)
                    .body(requestBody)
                    .retrieve()
                    .toEntity(String.class);

            if (!response.getStatusCode().is2xxSuccessful()) {
                throw new RuntimeException("SMS Gateway returned non-success status: " + response.getStatusCode());
            }
            log.info("SMS delivered successfully to gateway. Response: {}", response.getBody());

        } catch (Exception e) {
            log.error("Failed to execute SMS API call", e);
            throw e; // Bubble up for Kafka DLQ/Retry logic
        }
    }
}
