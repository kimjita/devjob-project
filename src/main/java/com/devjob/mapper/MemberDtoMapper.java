package com.devjob.mapper;

import com.devjob.domain.Member;
import com.devjob.dto.MemberResponse;

public class MemberDtoMapper {

    private MemberDtoMapper() {
    }

    public static MemberResponse toResponse(Member m) {
        return new MemberResponse(m.getId(), m.getEmail(), m.getRole());
    }
}
