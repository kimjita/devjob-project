package com.devjob.service;

import com.devjob.domain.Job;
import com.devjob.domain.JobStatus;
import com.devjob.dto.JobCreateRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;

public interface JobService {

    // 공고를 낸다.
    Job create(JobCreateRequest request);

    // 공고 하나 조회
    Optional<Job> getById(Long id);

    // 그 상태의 공고를 페이지로 나누어서 가져오기
    Page<Job> getByStatus(JobStatus status, Pageable pageable);

    void delete(Long id);
}
