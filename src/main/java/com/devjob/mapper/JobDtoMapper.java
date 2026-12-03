package com.devjob.mapper;

import com.devjob.domain.Job;
import com.devjob.dto.JobResponse;

public class JobDtoMapper {

    public JobDtoMapper() {
    }

    public static JobResponse toResponse(Job job) {
        return new JobResponse(job.getId(), job.getCompanyId(), job.getTitle(), job.getDescription(),
                job.getSalary(), job.getStatus());
    }
}
