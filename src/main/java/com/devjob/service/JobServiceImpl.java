package com.devjob.service;

import com.devjob.domain.Job;
import com.devjob.domain.JobStatus;
import com.devjob.dto.JobCreateRequest;
import com.devjob.exception.BusinessException;
import com.devjob.exception.ErrorCode;
import com.devjob.mapper.JobEntityMapper;
import com.devjob.repository.JobRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class JobServiceImpl implements JobService {

    private final JobRepository jobRepository;
    private final JobEntityMapper mapper;

    @Override
    @Transactional
    public Job create(JobCreateRequest request) {
        Job job = Job.post(request.companyId(), request.title(),
                request.description(), request.salary());
        return mapper.toDomain(jobRepository.save(mapper.toEntity(job)));
    }

    @Override
    public Optional<Job> getById(Long id) {
        return jobRepository.findById(id)
                .map(mapper::toDomain);
    }

    @Override
    public Page<Job> getByStatus(JobStatus status, Pageable pageable) {
        return jobRepository.findByStatus(status, pageable)
                .map(mapper::toDomain);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        if (!jobRepository.existsById(id)) {
            throw new BusinessException(ErrorCode.JOB_NOT_FOUND);
        }
        jobRepository.deleteById(id);
    }
}
