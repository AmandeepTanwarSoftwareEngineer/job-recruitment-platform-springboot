package com.achal.jobportal.notification;


import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

@Component
public class NotificationConsumer {

    private static final Logger log = LoggerFactory.getLogger(NotificationConsumer.class);

    private final JavaMailSender mailSender;

    public NotificationConsumer(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    // Spring keeps checking this topic and calls the method for each message.
    @KafkaListener(topics = "application-submitted")
    public void onApplication(ApplicationSubmittedEvent event) {
        SimpleMailMessage mail = new SimpleMailMessage();
        mail.setTo(event.recruiterEmail());
        mail.setSubject("New application for " + event.jobTitle());
        mail.setText(event.candidateName() + " applied for " + event.jobTitle());
        mailSender.send(mail);
        log.info("Email sent to {} for application {}", event.recruiterEmail(), event.applicationId());
    }
}
