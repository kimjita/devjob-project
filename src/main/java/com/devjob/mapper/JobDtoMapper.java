package com.devjob.mapper;

import com.devjob.domain.Job;
import com.devjob.dto.JobResponse;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface JobDtoMapper {

    JobResponse toResponse(Job job);

}
