package com.achal.jobportal.job.controller;

import com.achal.jobportal.job.dto.JobDetails;
import com.achal.jobportal.job.service.JobService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// Service-to-service endpoints. The gateway only forwards /api/**, so the browser cannot reach /internal/**.
// A valid token is still needed: the application service forwards the user's token.
@RestController
@RequestMapping("/internal/jobs")
public class InternalJobController {

    private final JobService jobService;

    public InternalJobController(JobService jobService) {
        this.jobService = jobService;
    }

    // 200 with the job and its owner, 404 if the job does not exist.
    @GetMapping("/{id}")
    public JobDetails job(@PathVariable Long id) {
        return jobService.getJobDetails(id);
    }
}
