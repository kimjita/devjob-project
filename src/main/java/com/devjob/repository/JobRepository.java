package com.devjob.repository;

import com.devjob.domain.JobStatus;
import com.devjob.entity.JobEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JobRepository extends JpaRepository<JobEntity, Long> {

    Page<JobEntity> findByStatus(JobStatus status, Pageable pageable);
}
