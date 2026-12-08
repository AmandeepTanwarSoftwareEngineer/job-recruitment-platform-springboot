package com.achal.jobportal.job.service;

import com.achal.jobportal.company.entity.Company;
import com.achal.jobportal.company.repository.CompanyRepository;
import com.achal.jobportal.dto.PageResponse;
import com.achal.jobportal.exception.BadRequestException;
import com.achal.jobportal.exception.ResourceNotFoundException;
import com.achal.jobportal.job.dto.JobDetails;
import com.achal.jobportal.job.dto.JobRequest;
import com.achal.jobportal.job.dto.JobResponse;
import com.achal.jobportal.job.entity.Job;
import com.achal.jobportal.job.repository.JobRepository;
import com.achal.jobportal.security.CurrentUser;
import com.achal.jobportal.security.CurrentUserProvider;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class JobService {

    // Jobs per page.
    private static final int PAGE_SIZE = 5;

    private final JobRepository jobRepository;
    private final CompanyRepository companyRepository;
    private final CurrentUserProvider currentUserProvider;

    public JobService(JobRepository jobRepository, CompanyRepository companyRepository,
                      CurrentUserProvider currentUserProvider) {
        this.jobRepository = jobRepository;
        this.companyRepository = companyRepository;
        this.currentUserProvider = currentUserProvider;
    }

    // A new job changes the first page, so the cached copy is removed.
    @CacheEvict(cacheNames = "firstJobs", allEntries = true)
    @Transactional
    public JobResponse createJob(JobRequest request) {
        // A job is posted under the logged-in recruiter's company, so the company must exist first.
        CurrentUser recruiter = currentUserProvider.getCurrentUser();
        Company company = companyRepository.findByRecruiterId(recruiter.id())
                .orElseThrow(() -> new BadRequestException("Create your company before posting a job"));

        Job job = new Job();
        job.setTitle(request.getTitle().trim());
        job.setDescription(request.getDescription());
        job.setLocation(request.getLocation());
        job.setSalary(request.getSalary());
        job.setJobType(request.getJobType());
        job.setCompany(company);

        Job saved = jobRepository.save(job);
        return JobResponse.from(saved);
    }

    // One page (page starts at 0) of the logged-in recruiter's company jobs. Empty if they have no company yet.
    @Transactional(readOnly = true)
    public PageResponse<JobResponse> getMyJobs(int page) {
        CurrentUser recruiter = currentUserProvider.getCurrentUser();
        Pageable pageable = pageOf(page);
        return companyRepository.findByRecruiterId(recruiter.id())
                .map(company -> jobRepository.findByCompanyIdOrderByCreatedAtDesc(company.getId(), pageable))
                .map(jobs -> PageResponse.from(jobs.map(JobResponse::from)))
                .orElseGet(() -> PageResponse.from(Page.empty(pageable)));
    }

    // One page (page starts at 0) of jobs from all companies, newest first. Job seekers browse this to apply.
    // Only the first page (the newest 5 jobs) is cached in Redis; other pages always come from the database.
    // #p0 is the first argument (page). A negative page is also the first page.
    @Cacheable(cacheNames = "firstJobs", key = "0", condition = "#p0 <= 0")
    @Transactional(readOnly = true)
    public PageResponse<JobResponse> getAllJobs(int page) {
        return PageResponse.from(jobRepository.findAllByOrderByCreatedAtDesc(pageOf(page)).map(JobResponse::from));
    }

    // For the application service: the job plus who owns it. 404 if there is no such job.
    @Transactional(readOnly = true)
    public JobDetails getJobDetails(Long id) {
        return jobRepository.findWithCompanyById(id)
                .map(JobDetails::from)
                .orElseThrow(() -> new ResourceNotFoundException("Job", "id", id));
    }

    // The size is fixed here, so a client can't ask for every job in one go. A negative page becomes 0.
    private static Pageable pageOf(int page) {
        return PageRequest.of(Math.max(page, 0), PAGE_SIZE);
    }
}
