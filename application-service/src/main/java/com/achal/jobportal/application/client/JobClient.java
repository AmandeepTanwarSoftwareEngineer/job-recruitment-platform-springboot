package com.achal.jobportal.application.client;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.GetExchange;

// Calls the job service over HTTP. Spring writes the implementation (see ServiceClientsConfig),
// a bit like Feign but built into Spring. A 404 is thrown as HttpClientErrorException.NotFound.
public interface JobClient {

    @GetExchange("/internal/jobs/{id}")
    JobDetails getJob(@PathVariable Long id);
}
