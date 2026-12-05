package com.devjob.dto;

import com.devjob.domain.JobStatus;

import java.time.LocalDateTime;

public record JobResponse(
        Long id,
        Long companyId,
        String companyName,
        String title,
        String description,
        Integer salary,
        JobStatus status,
        LocalDateTime updatedAt
) {
}
