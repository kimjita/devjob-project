package com.devjob.dto;

import com.devjob.domain.JobStatus;

public record JobResponse(
        Long id,
        Long companyId,
        String title,
        String description,
        Integer salary,
        JobStatus status
) {
}
