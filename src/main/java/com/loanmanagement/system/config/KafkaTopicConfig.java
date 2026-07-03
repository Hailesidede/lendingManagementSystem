package com.loanmanagement.system.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    @Bean
    public NewTopic overdueEventsTopic() {
        return TopicBuilder.name("loan.overdue.events")
                .partitions(3)
                .replicas(3) // In production, this would be 3
                .build();
    }

    @Bean
    public NewTopic paymentEventsTopic() {
        return TopicBuilder.name("loan.payment.events")
                .partitions(3)
                .replicas(1)
                .build();
    }
}
