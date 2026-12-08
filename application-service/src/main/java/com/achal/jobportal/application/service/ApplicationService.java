package com.achal.jobportal.application.service;

import com.achal.jobportal.application.client.CandidateClient;
import com.achal.jobportal.application.client.CandidateDetails;
import com.achal.jobportal.application.client.JobClient;
import com.achal.jobportal.application.client.JobDetails;
import com.achal.jobportal.application.dto.ApplicationRequest;
import com.achal.jobportal.application.dto.ApplicationResponse;
import com.achal.jobportal.application.dto.ApplicationStatusRequest;
import com.achal.jobportal.application.entity.Application;
import com.achal.jobportal.application.repository.ApplicationRepository;
import com.achal.jobportal.event.ApplicationSubmittedEvent;
import com.achal.jobportal.exception.BadRequestException;
import com.achal.jobportal.exception.DuplicateResourceException;
import com.achal.jobportal.exception.ResourceNotFoundException;
import com.achal.jobportal.exception.ServiceUnavailableException;
import com.achal.jobportal.security.CurrentUser;
import com.achal.jobportal.security.CurrentUserProvider;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ApplicationService {

    private final ApplicationRepository applicationRepository;
    private final CandidateClient candidateClient;
    private final JobClient jobClient;
    private final CurrentUserProvider currentUserProvider;
    private final ApplicationEventPublisher events;

    public ApplicationService(ApplicationRepository applicationRepository, CandidateClient candidateClient,
                              JobClient jobClient, CurrentUserProvider currentUserProvider,
                              ApplicationEventPublisher events) {
        this.applicationRepository = applicationRepository;
        this.candidateClient = candidateClient;
        this.jobClient = jobClient;
        this.currentUserProvider = currentUserProvider;
        this.events = events;
    }

    // ---------- Job seeker ----------

    @Transactional
    public ApplicationResponse apply(ApplicationRequest request) {
        // The recruiter sees the candidate's profile, so it must exist before applying.
        CandidateDetails candidate = loadMyCandidateProfile();
        JobDetails job = loadJob(request.getJobId());

        // One application per job -> 409 with a clear message.
        // (Two clicks at the same moment are still stopped by the unique key on job_id + candidate_id.)
        if (applicationRepository.existsByJobIdAndCandidateId(job.id(), candidate.id())) {
            throw new DuplicateResourceException("You have already applied to this job");
        }

        Application application = new Application();
        application.setJobId(job.id());
        application.setJobTitle(job.title());
        application.setCompanyName(job.companyName());
        application.setRecruiterId(job.recruiterId());
        application.setCandidateId(candidate.id());
        application.setCandidateUserId(candidate.userId());
        application.setCandidateName(candidate.name());
        application.setCandidateEmail(candidate.email());
        application.setCandidatePhone(candidate.phone());
        application.setCandidateSkills(candidate.skills());
        application.setCandidateExperienceYears(candidate.experienceYears());
        application.setCandidateLocation(candidate.currentLocation());
        application.setCandidateResumeUrl(candidate.resumeUrl());
        application.setCoverLetter(request.getCoverLetter());
        Application saved = applicationRepository.save(application);

        // ApplicationEventProducer sends this to Kafka after the database commit.
        events.publishEvent(new ApplicationSubmittedEvent(
                saved.getId(),
                candidate.name(),
                job.title(),
                job.recruiterEmail()));
        return ApplicationResponse.forCandidate(saved);
    }

    // The logged-in job seeker's applications. Empty if they have none yet.
    @Transactional(readOnly = true)
    public List<ApplicationResponse> getMyApplications() {
        CurrentUser user = currentUserProvider.getCurrentUser();
        return applicationRepository.findByCandidateUserIdOrderByAppliedAtDesc(user.id())
                .stream()
                .map(ApplicationResponse::forCandidate)
                .toList();
    }

    // ---------- Recruiter ----------

    // Applications to the logged-in recruiter's jobs. Empty if they have none yet.
    @Transactional(readOnly = true)
    public List<ApplicationResponse> getReceivedApplications() {
        CurrentUser recruiter = currentUserProvider.getCurrentUser();
        return applicationRepository.findByRecruiterIdOrderByAppliedAtDesc(recruiter.id())
                .stream()
                .map(ApplicationResponse::forRecruiter)
                .toList();
    }

    @Transactional
    public ApplicationResponse updateStatus(Long applicationId, ApplicationStatusRequest request) {
        CurrentUser recruiter = currentUserProvider.getCurrentUser();
        // Another company's application gets the same 404 as a missing one,
        // so a recruiter cannot find out which application ids exist.
        Application application = applicationRepository.findById(applicationId)
                .filter(found -> found.getRecruiterId().equals(recruiter.id()))
                .orElseThrow(() -> new ResourceNotFoundException("Application", "id", applicationId));

        application.setStatus(request.getStatus());
        application.setRecruiterNote(request.getRecruiterNote());
        application.setReviewedAt(LocalDateTime.now());

        // saveAndFlush runs @PreUpdate now, so the response has the new updatedAt.
        Application saved = applicationRepository.saveAndFlush(application);
        return ApplicationResponse.forRecruiter(saved);
    }

    // ---------- Calls to other services ----------

    // 404 from the candidate service -> 400 here, with the same message as before the split.
    private CandidateDetails loadMyCandidateProfile() {
        try {
            return candidateClient.getMyProfile();
        } catch (HttpClientErrorException.NotFound e) {
            throw new BadRequestException("Create your profile before applying");
        } catch (RestClientException e) {
            throw new ServiceUnavailableException("Candidate service");
        }
    }

    private JobDetails loadJob(Long jobId) {
        try {
            return jobClient.getJob(jobId);
        } catch (HttpClientErrorException.NotFound e) {
            throw new ResourceNotFoundException("Job", "id", jobId);
        } catch (RestClientException e) {
            throw new ServiceUnavailableException("Job service");
        }
    }
}
