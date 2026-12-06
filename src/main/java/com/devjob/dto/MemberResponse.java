package com.devjob.dto;

import com.devjob.domain.Role;

public record MemberResponse(
        Long id,
        String email,
        Role role
) {
}
