package com.devjob.domain;

import java.time.LocalDateTime;
import lombok.Getter;

@Getter
public class Job {

    private final Long id;
    private final Company company;
    private String title;
    private String description;
    private Integer salary;
    private JobStatus status;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;

    public static Job post(Company company, String title, String description, Integer salary) {
        return new Job(null, company, title, description, salary, JobStatus.OPEN, null, null);
    }

    public Job(Long id, Company company, String title, String description, Integer salary,
               JobStatus status, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.company = company;
        this.title = title;
        this.description = description;
        this.salary = salary;
        this.status = status;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public void update(String title, String description, Integer salary) {
        this.title = title;
        this.description = description;
        this.salary = salary;
    }

    public void close() {
        this.status = JobStatus.CLOSED;
    }

    public boolean isClosed() {
        return this.status == JobStatus.CLOSED;
    }
}
