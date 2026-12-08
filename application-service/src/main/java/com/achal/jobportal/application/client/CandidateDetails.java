package com.achal.jobportal.application.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

// The answer of GET /api/candidates/me in the candidate service (only the fields used here).
@JsonIgnoreProperties(ignoreUnknown = true)
public record CandidateDetails(
        Long id,
        Long userId,
        String name,
        String email,
        String phone,
        String skills,
        Integer experienceYears,
        String currentLocation,
        String resumeUrl) {
}
