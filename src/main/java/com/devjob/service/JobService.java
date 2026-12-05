package com.devjob.service;

import com.devjob.domain.Job;
import com.devjob.domain.JobStatus;
import com.devjob.dto.JobCreateRequest;
import java.util.Optional;

import com.devjob.dto.JobUpdateRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * 채용 공고에 관한 응용 서비스.
 *
 * <p>⚠️ 돌려주는 것은 도메인 타입이다 — 요청 · 응답 타입은 컨트롤러의 것이지 서비스의 것이 아니다.
 * 페이징({@link Page})은 스프링의 것이지만 담기는 것은 도메인이다.
 *
 * <p>⚠️ 표시({@code @Transactional} · {@code @Cacheable} 등)는 구현 클래스에 둔다 —
 * 표시는 그것을 실제로 수행하는 쪽의 사정이다.
 */
public interface JobService {

    /** 공고를 낸다. 회사가 없으면 실패한다. */
    Job create(JobCreateRequest req);

    /** 공고 하나. 없으면 비어 있다. */
    Optional<Job> getById(Long id);

    /** 그 상태의 공고를 페이지로 나눠 가져온다. */
    Page<Job> getByStatus(JobStatus status, Pageable pageable);

    /** 공고를 지운다. */
    void delete(Long id);

    Page<Job> search(String keyword, String location, Pageable pageable);

    Job update(Long id, JobUpdateRequest req);
}
