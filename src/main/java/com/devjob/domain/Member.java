package com.devjob.domain;

import java.time.LocalDateTime;
import lombok.Getter;

/**
 * 회원. <b>업무 규칙이 있는 곳</b>이다.
 *
 * <p>⚠️ 저장 장치를 모른다 — {@code @Entity} 는 {@link com.devjob.entity.MemberEntity} 에 있다.
 * 표를 고치는 일과 업무 규칙을 고치는 일은 바뀌는 까닭이 다르므로 곳을 나눈다.
 *
 * <p>⚠️ 비밀번호는 <b>이미 감춰진 것</b>만 받는다. 감추는 일(인코더)은 서비스의 사정이다.
 */
@Getter
public class Member {

    private final Long id;
    private final String email;
    private final String password;
    private Role role;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;

    /** 가입한다. 처음에는 일반 사용자다. */
    public static Member join(String email, String encodedPassword) {
        return new Member(null, email, encodedPassword, Role.USER, null, null);
    }

    public Member(Long id, String email, String password, Role role, LocalDateTime createdAt,
                  LocalDateTime updatedAt) {
        this.id = id;
        this.email = email;
        this.password = password;
        this.role = role;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    /** 관리자가 회원의 권한(USER/ADMIN)을 바꾼다. */
    public void changeRole(Role role) {
        this.role = role;
    }

    /** 관리자인가. 역할 값을 밖에서 비교하지 않게 한다. */
    public boolean isAdmin() {
        return this.role == Role.ADMIN;
    }
}
