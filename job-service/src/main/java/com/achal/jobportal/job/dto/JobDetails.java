package com.achal.jobportal.job.dto;

import com.achal.jobportal.job.entity.Job;

// Sent only to other services (GET /internal/jobs/{id}), never to the browser,
// because it has the recruiter's email.
public record JobDetails(
        Long id,
        String title,
        Long companyId,
        String companyName,
        Long recruiterId,
        String recruiterEmail) {

    public static JobDetails from(Job job) {
        return new JobDetails(
                job.getId(),
                job.getTitle(),
                job.getCompany().getId(),
                job.getCompany().getName(),
                job.getCompany().getRecruiterId(),
                job.getCompany().getRecruiterEmail());
    }
}
