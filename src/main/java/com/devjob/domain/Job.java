package com.devjob.domain;

import java.time.LocalDateTime;
import lombok.Getter;

/**
 * 채용 공고. <b>업무 규칙이 있는 곳</b>이다.
 *
 * <p>⚠️ 저장 장치를 모른다 — {@code @Entity} 도 {@code @ManyToOne} 도 여기 없다. 그것들은
 * {@link com.devjob.entity.JobEntity} 에 있다. 여기서 회사는 <b>도메인 타입</b>이다.
 *
 * <p>⚠️ 상태를 설정자로 찍어 넣지 않는다. {@code close()} 는 「마감한다」는 뜻을 갖지만
 * {@code setStatus(CLOSED)} 는 아무 일도 하지 않는다.
 */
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

    /** 새 공고를 낸다. 처음에는 열려 있다. */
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

    /** 제목 · 설명 · 연봉을 한 번에 바꾼다. */
    public void update(String title, String description, Integer salary) {
        this.title = title;
        this.description = description;
        this.salary = salary;
    }

    /** 마감한다. */
    public void close() {
        this.status = JobStatus.CLOSED;
    }

    /** 마감된 공고인가. */
    public boolean isClosed() {
        return this.status == JobStatus.CLOSED;
    }
}
