package com.devjob.mapper;

import com.devjob.domain.Job;
import com.devjob.dto.JobResponse;

/**
 * 컨트롤러에서 오가는 타입과 도메인 타입 사이를 바꾸는 곳.
 *
 * <p>⚠️ 연관된 회사의 값은 companyName 처럼 평탄화해서 내보낸다.
 */
public final class JobDtoMapper {

    private JobDtoMapper() {
    }

    public static JobResponse toResponse(Job j) {
        return new JobResponse(
                j.getId(),
                j.getCompany().getId(),
                j.getCompany().getName(),
                j.getTitle(),
                j.getDescription(),
                j.getSalary(),
                j.getStatus(),
                j.getUpdatedAt());
    }
}
