package com.achal.jobportal.event;

// Sent by the candidate service (topic "candidate-profile-updated") every time a job seeker saves
// their profile. The application service keeps its copy of the candidate details up to date with it.
public record CandidateProfileUpdatedEvent(
        Long candidateId,
        Long userId,
        String name,
        String email,
        String phone,
        String skills,
        Integer experienceYears,
        String currentLocation,
        String resumeUrl) {
}
