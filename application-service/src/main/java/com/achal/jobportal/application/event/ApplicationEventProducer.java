package com.achal.jobportal.application.event;

import com.achal.jobportal.event.ApplicationSubmittedEvent;
import org.apache.kafka.clients.admin.NewTopic;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.transaction.event.TransactionalEventListener;

@Configuration
public class ApplicationEventProducer {

    public static final String TOPIC = "application-submitted";

    private static final Logger log = LoggerFactory.getLogger(ApplicationEventProducer.class);
    private final KafkaTemplate<String, Object> kafkaTemplate;

    public ApplicationEventProducer(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    // Creates the topic at startup if it does not exist yet.
    @Bean
    public NewTopic applicationSubmittedTopic() {
        return TopicBuilder.name(TOPIC).build();
    }

    // Runs only after the application is committed. The notification service reads the topic.
    @TransactionalEventListener
    public void send(ApplicationSubmittedEvent event) {
        try {
            // topic, key, message
            kafkaTemplate.send(TOPIC, event.applicationId().toString(), event)
                    .whenComplete((result, error) -> {
                        if (error != null) log.error("Kafka send failed: {}", event, error);
                    });
        } catch (Exception e) {
            log.error("Kafka send failed: {}", event, e);
        }
    }
}
