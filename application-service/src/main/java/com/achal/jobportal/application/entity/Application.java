package com.achal.jobportal.application.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

// Jobs and candidates live in other services' databases, so they are plain ids here (no @ManyToOne).
// The details shown in the lists (job title, candidate name, ...) are copied in when the candidate
// applies, so the lists need no calls to other services. Candidate details are kept up to date
// from the "candidate-profile-updated" Kafka topic (see CandidateProfileListener).
@Entity
@Table(
        name = "applications",
        // A candidate can apply to the same job only once.
        uniqueConstraints = @UniqueConstraint(
                name = "uk_applications_job_candidate",
                columnNames = {"job_id", "candidate_id"}
        ),
        indexes = {
                @Index(name = "idx_applications_candidate_user", columnList = "candidate_user_id"),
                @Index(name = "idx_applications_recruiter", columnList = "recruiter_id")
        }
)
@Getter
@Setter
@NoArgsConstructor
public class Application {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ---------- The job (from the job service) ----------

    @Column(name = "job_id", nullable = false)
    private Long jobId;

    @Column(nullable = false, length = 150)
    private String jobTitle;

    private String companyName;

    // The recruiter who owns the job. Only they can see and review this application.
    @Column(name = "recruiter_id", nullable = false)
    private Long recruiterId;

    // ---------- The candidate (from the candidate service) ----------

    @Column(name = "candidate_id", nullable = false)
    private Long candidateId;

    // The job seeker's user id (the token's "sub"), for "my applications".
    @Column(name = "candidate_user_id", nullable = false)
    private Long candidateUserId;

    @Column(length = 100)
    private String candidateName;

    @Column(length = 150)
    private String candidateEmail;

    @Column(length = 20)
    private String candidatePhone;

    @Column(length = 1000)
    private String candidateSkills;

    private Integer candidateExperienceYears;

    @Column(length = 100)
    private String candidateLocation;

    @Column(length = 500)
    private String candidateResumeUrl;

    // ---------- The application itself ----------

    // Saved as text ("APPLIED") instead of a number, so reordering the enum is safe.
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ApplicationStatus status = ApplicationStatus.APPLIED;

    @Column(length = 2000)
    private String coverLetter;

    @Column(length = 1000)
    private String recruiterNote;

    @Column(nullable = false, updatable = false)
    private LocalDateTime appliedAt;

    // Set manually in the service when the recruiter reviews the application.
    private LocalDateTime reviewedAt;

    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        appliedAt = LocalDateTime.now();
        updatedAt = appliedAt;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
