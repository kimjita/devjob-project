package com.devjob.service;

import com.devjob.domain.Job;
import com.devjob.domain.JobStatus;
import com.devjob.dto.JobCreateRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class JobServiceImpl implements JobService {

    private final Map<Long, Job> store = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong(0);

    @Override
    public Job create(JobCreateRequest request) {
        long id = sequence.incrementAndGet();
        Job job = new Job(id, request.companyId(), request.title(),
                request.description(), request.salary(), JobStatus.OPEN);
        store.put(id, job);
        return job;
    }

    @Override
    public Optional<Job> getById(Long id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public Page<Job> getByStatus(String status, int page, int size) {
        JobStatus jobStatus = JobStatus.valueOf(status.toUpperCase());
        List<Job> filtered = new ArrayList<>();
        store.values()
                .stream()
                .filter(job -> job.getStatus() == jobStatus)
                .forEach(filtered::add);
        filtered.sort(Comparator.comparingLong(Job::getId));
        int from = Math.min(page * size, filtered.size());
        int to = Math.min(from + size, filtered.size());
        return new PageImpl<>(filtered.subList(from, to), PageRequest.of(page, size), filtered.size());
    }

    @Override
    public void delete(Long id) {
        store.remove(id);
    }
}
