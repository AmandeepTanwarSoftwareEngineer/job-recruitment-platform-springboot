package com.achal.jobportal.application.repository;

import com.achal.jobportal.application.entity.Application;
import com.achal.jobportal.event.CandidateProfileUpdatedEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ApplicationRepository extends JpaRepository<Application, Long> {

    boolean existsByJobIdAndCandidateId(Long jobId, Long candidateId);

    // A job seeker's applications, newest first.
    List<Application> findByCandidateUserIdOrderByAppliedAtDesc(Long candidateUserId);

    // Applications to any job of one recruiter, newest first.
    List<Application> findByRecruiterIdOrderByAppliedAtDesc(Long recruiterId);

    // Copies a candidate's new profile into all their applications, in one UPDATE.
    // ":#{#p.name()}" reads a field of the event passed in as "p".
    @Modifying
    @Query("""
            update Application a set
                a.candidateName = :#{#p.name()},
                a.candidateEmail = :#{#p.email()},
                a.candidatePhone = :#{#p.phone()},
                a.candidateSkills = :#{#p.skills()},
                a.candidateExperienceYears = :#{#p.experienceYears()},
                a.candidateLocation = :#{#p.currentLocation()},
                a.candidateResumeUrl = :#{#p.resumeUrl()}
            where a.candidateUserId = :#{#p.userId()}
            """)
    int updateCandidateDetails(@Param("p") CandidateProfileUpdatedEvent profile);
}
