package com.devjob.domain;

import lombok.Getter;

import java.time.LocalDateTime;

@Getter
public class Company {
    private final Long id;
    private final String name;
    private final String location;
    private final LocalDateTime createdAt;

    public static Company of(String name, String location) {
        return new Company(null, name, location, null);
    }

    public Company(Long id, String name, String location, LocalDateTime createdAt) {
        this.id = id;
        this.name = name;
        this.location = location;
        this.createdAt = createdAt;
    }


}
