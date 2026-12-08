package com.achal.jobportal.event;

// Sent by the application service (topic "application-submitted"), read by the notification service.
public record ApplicationSubmittedEvent(
        Long applicationId,
        String candidateName,
        String jobTitle,
        String recruiterEmail) {
}