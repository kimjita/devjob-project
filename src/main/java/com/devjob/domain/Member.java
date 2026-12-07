package com.devjob.domain;

import java.time.LocalDateTime;
import lombok.Getter;

@Getter
public class Member {

    private final Long id;
    private final String email;
    private final String password;
    private Role role;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;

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

    public void changeRole(Role role) {
        this.role = role;
    }

    public boolean isAdmin() {
        return this.role == Role.ADMIN;
    }
}
