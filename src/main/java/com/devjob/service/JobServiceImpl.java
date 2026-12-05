package com.devjob.service;

import com.devjob.domain.Company;
import com.devjob.domain.Job;
import com.devjob.domain.JobStatus;
import com.devjob.dto.JobCreateRequest;
import com.devjob.dto.JobUpdateRequest;
import com.devjob.entity.JobEntity;
import com.devjob.exception.BusinessException;
import com.devjob.exception.ErrorCode;
import com.devjob.mapper.JobDtoMapper;
import com.devjob.mapper.JobEntityMapper;
import com.devjob.repository.CompanyRepository;
import com.devjob.repository.JobRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 2.6절: Job ↔ Company 연관관계 적용.
 * 등록 시 companyId로 Company를 조회해 연관관계를 맺는다.
 * company 는 LAZY 라 회사 값에 접근하는 순간 회사를 따로 조회한다(페치 조인은 2.7절).
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class JobServiceImpl implements JobService {

    private final JobRepository jobRepository;
    private final CompanyRepository companyRepository;

    @Transactional
    @Override
    public Job create(JobCreateRequest req) {
        Company company = companyRepository.findById(req.companyId())
                .map(JobEntityMapper::toDomain)
                .orElseThrow(() -> new BusinessException(ErrorCode.COMPANY_NOT_FOUND));
        Job job = Job.post(company, req.title(), req.description(), req.salary());
        return JobEntityMapper.toDomain(jobRepository.save(JobEntityMapper.toEntity(job)));
    }

    @Override
    public Optional<Job> getById(Long id) {
        return jobRepository.findById(id)
                .map(JobEntityMapper::toDomain);
    }

    @Override
    public Page<Job> getByStatus(JobStatus status, Pageable pageable) {
        return jobRepository.findByStatusWithCompany(status, pageable)
                .map(JobEntityMapper::toDomain);
    }

    @Transactional
    @Override
    public Page<Job> search(String keyword, String location, Pageable pageable) {
        return jobRepository.searchJobs(keyword, location, pageable)
                .map(JobEntityMapper::toDomain);
    }

    @Transactional
    @Override
    public Job update(Long id, JobUpdateRequest req) {
        Job job = jobRepository.findById(id)
                .map(JobEntityMapper::toDomain)
                .orElseThrow(() -> new BusinessException(ErrorCode.JOB_NOT_FOUND));
        job.update(req.title(), req.description(), req.salary());
        JobEntity saved = jobRepository.saveAndFlush(JobEntityMapper.toEntity(job));
        return JobEntityMapper.toDomain(saved);
    }

    @Transactional
    @Override
    public void delete(Long id) {
        if (!jobRepository.existsById(id)) {
            throw new BusinessException(ErrorCode.JOB_NOT_FOUND);
        }
        jobRepository.deleteById(id);
    }
}
