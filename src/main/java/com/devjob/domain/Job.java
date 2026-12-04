package com.devjob.domain;

import lombok.Getter;

import java.time.LocalDateTime;

@Getter
public class Job {
    private final Long id;
    private final Long companyId;
    private String title;
    private String description;
    private Integer salary;
    private JobStatus status;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;

    public static Job post(Long companyId, String title, String description, Integer salary) {
        return new Job(null, companyId, title, description, salary, JobStatus.OPEN, null, null);
    }

    public void close() {
        this.status = JobStatus.CLOSED;
    }

    public boolean isClosed() {
        return this.status == JobStatus.CLOSED;
    }

    public Job(Long id, Long companyId, String title, String description, Integer salary,
               JobStatus status, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.companyId = companyId;
        this.title = title;
        this.description = description;
        this.salary = salary;
        this.status = status;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }
}
