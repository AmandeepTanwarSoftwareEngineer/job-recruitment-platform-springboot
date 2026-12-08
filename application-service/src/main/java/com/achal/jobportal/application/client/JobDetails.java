package com.achal.jobportal.application.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

// The answer of GET /internal/jobs/{id} in the job service.
@JsonIgnoreProperties(ignoreUnknown = true)
public record JobDetails(
        Long id,
        String title,
        Long companyId,
        String companyName,
        Long recruiterId,
        String recruiterEmail) {
}
