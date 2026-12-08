package com.achal.jobportal.application.event;

import com.achal.jobportal.application.repository.ApplicationRepository;
import com.achal.jobportal.event.CandidateProfileUpdatedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

// When a job seeker edits their profile in the candidate service, update the copy of their
// details stored on their applications, so recruiters always see the current profile.
@Component
public class CandidateProfileListener {

    private static final Logger log = LoggerFactory.getLogger(CandidateProfileListener.class);

    private final ApplicationRepository applicationRepository;

    public CandidateProfileListener(ApplicationRepository applicationRepository) {
        this.applicationRepository = applicationRepository;
    }

    @KafkaListener(topics = "candidate-profile-updated")
    @Transactional
    public void onProfileUpdated(CandidateProfileUpdatedEvent event) {
        int updated = applicationRepository.updateCandidateDetails(event);
        log.info("Updated candidate details on {} application(s) of user {}", updated, event.userId());
    }
}
