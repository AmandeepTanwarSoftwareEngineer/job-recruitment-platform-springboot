package com.achal.jobportal.notification;


import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;

@Component
public class NotificationConsumer {

    private static final Logger log = LoggerFactory.getLogger(NotificationConsumer.class);

    // Spring keeps checking this topic and calls the method for each message.
    @KafkaListener(topics = "application-submitted")
        public void onApplication(ApplicationSubmittedEvent event) {
        log.info("EMAIL to {}: {} applied for {}",
                event.recruiterEmail(), event.candidateName(), event.jobTitle());
    }
}
