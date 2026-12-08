package com.achal.jobportal.candidate.service;

import com.achal.jobportal.candidate.dto.CandidateRequest;
import com.achal.jobportal.candidate.dto.CandidateResponse;
import com.achal.jobportal.candidate.entity.Candidate;
import com.achal.jobportal.candidate.repository.CandidateRepository;
import com.achal.jobportal.event.CandidateProfileUpdatedEvent;
import com.achal.jobportal.exception.ResourceNotFoundException;
import com.achal.jobportal.security.CurrentUser;
import com.achal.jobportal.security.CurrentUserProvider;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CandidateService {

    private final CandidateRepository candidateRepository;
    private final CurrentUserProvider currentUserProvider;
    private final ApplicationEventPublisher events;

    public CandidateService(CandidateRepository candidateRepository, CurrentUserProvider currentUserProvider,
                            ApplicationEventPublisher events) {
        this.candidateRepository = candidateRepository;
        this.currentUserProvider = currentUserProvider;
        this.events = events;
    }

    // The logged-in job seeker's profile, or 404 if they have not created one yet.
    @Transactional(readOnly = true)
    public CandidateResponse getMyProfile() {
        CurrentUser user = currentUserProvider.getCurrentUser();
        return candidateRepository.findByUserId(user.id())
                .map(CandidateResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("You have not created your profile yet"));
    }

    // Creates the profile the first time, updates it after that. One user = one profile.
    @Transactional
    public CandidateResponse saveMyProfile(CandidateRequest request) {
        CurrentUser user = currentUserProvider.getCurrentUser();
        Candidate candidate = candidateRepository.findByUserId(user.id())
                .orElseGet(() -> {
                    Candidate created = new Candidate();
                    created.setUserId(user.id());
                    return created;
                });
        candidate.setName(user.name());
        candidate.setEmail(user.email());
        candidate.setPhone(request.getPhone());
        candidate.setSkills(request.getSkills().trim());
        candidate.setExperienceYears(request.getExperienceYears());
        candidate.setCurrentLocation(request.getCurrentLocation());
        candidate.setResumeUrl(request.getResumeUrl());
        // saveAndFlush runs @PreUpdate now, so the response has the new updatedAt.
        Candidate saved = candidateRepository.saveAndFlush(candidate);

        // CandidateEventProducer sends this to Kafka after the database commit,
        // so recruiters see the new details on applications already sent.
        events.publishEvent(new CandidateProfileUpdatedEvent(
                saved.getId(), saved.getUserId(), saved.getName(), saved.getEmail(), saved.getPhone(),
                saved.getSkills(), saved.getExperienceYears(), saved.getCurrentLocation(), saved.getResumeUrl()));
        return CandidateResponse.from(saved);
    }
}
