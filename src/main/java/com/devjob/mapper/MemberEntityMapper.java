package com.devjob.mapper;

import com.devjob.domain.Member;
import com.devjob.entity.MemberEntity;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface MemberEntityMapper {

    MemberEntity toEntity(Member member);

    Member toDomain(MemberEntity entity);
}
