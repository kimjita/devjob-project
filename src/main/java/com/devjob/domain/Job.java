package com.devjob.domain;

import lombok.Getter;

@Getter
public class Job {
    private final Long id;
    private final Long companyId;
    private String title;
    private String description;
    private Integer salary;
    private JobStatus status;

    public static Job post(Long companyId, String title, String description, Integer salary) {
        return new Job(null, companyId, title, description, salary, JobStatus.OPEN);
    }

    public void close() {
        this.status = JobStatus.CLOSED;
    }

    public boolean isClosed() {
        return this.status == JobStatus.CLOSED;
    }

    public Job(Long id, Long companyId, String title, String description, Integer salary, JobStatus status) {
        this.id = id;
        this.companyId = companyId;
        this.title = title;
        this.description = description;
        this.salary = salary;
        this.status = status;
    }
}
