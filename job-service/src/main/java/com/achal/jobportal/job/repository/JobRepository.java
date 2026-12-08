package com.achal.jobportal.job.repository;

import com.achal.jobportal.job.entity.Job;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface JobRepository extends JpaRepository<Job, Long> {
    // One page of a company's jobs, newest first.
    @EntityGraph(attributePaths = "company")
    Page<Job> findByCompanyIdOrderByCreatedAtDesc(Long companyId, Pageable pageable);

    // One page of every job, newest first. The company is loaded in the same query (not one per job).
    @EntityGraph(attributePaths = "company")
    Page<Job> findAllByOrderByCreatedAtDesc(Pageable pageable);

    // One job with its company, in one query.
    @EntityGraph(attributePaths = "company")
    Optional<Job> findWithCompanyById(Long id);
}
