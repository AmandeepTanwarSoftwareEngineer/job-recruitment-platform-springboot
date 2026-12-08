package com.achal.jobportal.candidate.event;

import com.achal.jobportal.event.CandidateProfileUpdatedEvent;
import org.apache.kafka.clients.admin.NewTopic;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.transaction.event.TransactionalEventListener;

@Configuration
public class CandidateEventProducer {

    public static final String TOPIC = "candidate-profile-updated";

    private static final Logger log = LoggerFactory.getLogger(CandidateEventProducer.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public CandidateEventProducer(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    // Creates the topic at startup if it does not exist yet.
    @Bean
    public NewTopic candidateProfileUpdatedTopic() {
        return TopicBuilder.name(TOPIC).build();
    }

    // Runs only after the profile is committed. The key is the user id, so all updates
    // of one candidate go to the same partition and stay in order.
    @TransactionalEventListener
    public void send(CandidateProfileUpdatedEvent event) {
        try {
            kafkaTemplate.send(TOPIC, event.userId().toString(), event)
                    .whenComplete((result, error) -> {
                        if (error != null) log.error("Kafka send failed: {}", event, error);
                    });
        } catch (Exception e) {
            log.error("Kafka send failed: {}", event, e);
        }
    }
}
