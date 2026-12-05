package com.devjob.mapper;

import com.devjob.domain.Company;
import com.devjob.domain.Job;
import com.devjob.entity.CompanyEntity;
import com.devjob.entity.JobEntity;

/** 도메인 타입과 저장 구조 사이를 바꾸는 곳. */
public final class JobEntityMapper {

    private JobEntityMapper() {
    }

    public static CompanyEntity toEntity(Company c) {
        return new CompanyEntity(c.getId(), c.getName(), c.getLocation(), c.getCreatedAt());
    }

    public static Company toDomain(CompanyEntity e) {
        return new Company(e.getId(), e.getName(), e.getLocation(), e.getCreatedAt());
    }

    public static JobEntity toEntity(Job j) {
        return new JobEntity(j.getId(), toEntity(j.getCompany()), j.getTitle(),
                j.getDescription(), j.getSalary(), j.getStatus(), j.getCreatedAt(),
                j.getUpdatedAt());
    }

    public static Job toDomain(JobEntity e) {
        return new Job(e.getId(), toDomain(e.getCompany()), e.getTitle(), e.getDescription(),
                e.getSalary(), e.getStatus(), e.getCreatedAt(), e.getUpdatedAt());
    }
}
