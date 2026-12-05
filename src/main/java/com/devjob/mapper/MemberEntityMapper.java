package com.devjob.mapper;

import com.devjob.domain.Member;
import com.devjob.entity.MemberEntity;

/** 도메인 타입과 저장 구조 사이를 바꾸는 곳. */
public final class MemberEntityMapper {

    private MemberEntityMapper() {
    }

    public static MemberEntity toEntity(Member m) {
        return new MemberEntity(m.getId(), m.getEmail(), m.getPassword(), m.getRole(),
                m.getCreatedAt(), m.getUpdatedAt());
    }

    public static Member toDomain(MemberEntity e) {
        return new Member(e.getId(), e.getEmail(), e.getPassword(), e.getRole(),
                e.getCreatedAt(), e.getUpdatedAt());
    }
}
