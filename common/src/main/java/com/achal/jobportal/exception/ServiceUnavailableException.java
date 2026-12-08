package com.achal.jobportal.exception;

import org.springframework.http.HttpStatus;

// 503 - another service this one needs is down or too slow.
// Example: throw new ServiceUnavailableException("Job service");
//          -> "Job service is not available right now. Please try again later."
public class ServiceUnavailableException extends ApiException {

    public ServiceUnavailableException(String service) {
        super(HttpStatus.SERVICE_UNAVAILABLE, service + " is not available right now. Please try again later.");
    }
}
