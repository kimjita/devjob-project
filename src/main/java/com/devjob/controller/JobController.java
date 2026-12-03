package com.devjob.controller;

import com.devjob.dto.ApiResponse;
import com.devjob.dto.JobCreateRequest;
import com.devjob.dto.JobResponse;
import com.devjob.mapper.JobDtoMapper;
import com.devjob.service.JobService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/jobs")
@RequiredArgsConstructor
public class JobController {

    private final JobService jobService;

    @PostMapping
    public ApiResponse<JobResponse> create(@RequestBody @Valid JobCreateRequest request) {
        return ApiResponse.ok(JobDtoMapper.toResponse(jobService.create(request)));
    }

    @GetMapping("/{id}")
    public ApiResponse<JobResponse> getJob(@PathVariable Long id) {
        return ApiResponse.ok(jobService.getById(id).map(JobDtoMapper::toResponse).orElse(null));
    }

    @GetMapping
    public ApiResponse<Page<JobResponse>> getJobs(
            @RequestParam(defaultValue = "OPEN") String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(jobService.getByStatus(status, page, size).map(JobDtoMapper::toResponse));
    }
}
