package com.achal.jobportal.notification;


import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class ApplicationEventProducer {

    private static final Logger log = LoggerFactory.getLogger(ApplicationEventProducer.class);
    private final KafkaTemplate<String, Object> kafkaTemplate;

    public ApplicationEventProducer(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    @TransactionalEventListener
    public void send(ApplicationSubmittedEvent event) {
        try {
            // topic, key, message
            kafkaTemplate.send("application-submitted", event.applicationId().toString(), event)
                    .whenComplete((result, error) -> {
                        if (error != null) log.error("Kafka send failed: {}", event, error);
                    });
        } catch (Exception e) {
            log.error("Kafka send failed: {}", event, e);
        }
    }
}
