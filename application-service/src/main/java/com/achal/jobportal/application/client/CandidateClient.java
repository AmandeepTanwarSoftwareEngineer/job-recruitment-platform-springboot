package com.achal.jobportal.application.client;

import org.springframework.web.service.annotation.GetExchange;

// Calls the candidate service over HTTP, as the logged-in job seeker (their token is forwarded).
// A 404 (no profile yet) is thrown as HttpClientErrorException.NotFound.
public interface CandidateClient {

    @GetExchange("/api/candidates/me")
    CandidateDetails getMyProfile();
}
