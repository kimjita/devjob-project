package com.devjob.controller;

import com.devjob.domain.JobStatus;
import com.devjob.dto.*;
import com.devjob.mapper.JobDtoMapper;
import com.devjob.service.JobService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

import java.net.URI;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * 채용 공고 API.
 * <p>
 * - POST   /api/jobs       → 201 Created + Location 헤더
 * - GET    /api/jobs/{id}  → 200 OK / 404 Not Found
 * - GET    /api/jobs       → status + Pageable(page/size/sort) 기반 페이징 목록
 * - DELETE /api/jobs/{id}  → 204 No Content
 */
@RestController
@RequestMapping("/api/jobs")
@RequiredArgsConstructor
@Tag(name = "채용 공고", description = "Job API")
public class JobController {

    private final JobService jobService;

    @Operation(summary = "채용 공고 등록", description = "새 채용 공고를 등록합니다")
    @PostMapping
    public ResponseEntity<ApiResponse<JobResponse>> create(@RequestBody @Valid JobCreateRequest req) {
        JobResponse job = JobDtoMapper.toResponse(jobService.create(req));
        URI location = URI.create("/api/jobs/" + job.id());
        return ResponseEntity.created(location)
                .body(ApiResponse.ok(job));
    }

    @Operation(summary = "채용 공고 단건 조회")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<JobResponse>> getOne(@PathVariable Long id) {
        return jobService.getById(id)
                .map(JobDtoMapper::toResponse)
                .map(job -> ResponseEntity.ok(ApiResponse.ok(job)))
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "채용 공고 목록 조회")
    @GetMapping
    public ApiResponse<PageResponse<JobResponse>> getJobs(
            @RequestParam(defaultValue = "OPEN") JobStatus status,
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ApiResponse.ok(PageResponse.of(
                jobService.getByStatus(status, pageable).map(JobDtoMapper::toResponse)));
    }

    @Operation(summary = "채용 공고 검색")
    @GetMapping("/search")
    public ApiResponse<PageResponse<JobResponse>> search(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String location,
            @PageableDefault(size = 10, sort = "createdAt",
                    direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ApiResponse.ok(PageResponse.of(
                jobService.search(keyword, location, pageable)
                        .map(JobDtoMapper::toResponse)));
    }

    @Operation(summary = "채용 공고 수정")
    @PutMapping("/{id}")
    public ApiResponse<JobResponse> update(@PathVariable Long id,
                                           @RequestBody @Valid JobUpdateRequest req) {
        return ApiResponse.ok(JobDtoMapper.toResponse(jobService.update(id, req)));
    }

    @Operation(summary = "채용 공고 삭제")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        jobService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
