package com.achal.jobportal.notification;

public record ApplicationSubmittedEvent(
        Long applicationId,
        String candidateName,
        String jobTitle,
        String recruiterEmail) {
}