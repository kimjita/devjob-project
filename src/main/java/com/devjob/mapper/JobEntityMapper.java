package com.devjob.mapper;

import com.devjob.domain.Job;
import com.devjob.entity.JobEntity;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface JobEntityMapper {

    JobEntity toEntity(Job job);

    Job toDomain(JobEntity entity);
}
