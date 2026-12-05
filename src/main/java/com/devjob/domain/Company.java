package com.devjob.domain;

import java.time.LocalDateTime;
import lombok.Getter;

/**
 * 회사.
 *
 * <p>⚠️ 저장 장치를 모른다 — {@code @Entity} 는 {@link com.devjob.entity.CompanyEntity} 에 있다.
 *
 * <p>⚠️ 공고 목록을 갖지 않는다. 저장 구조에는 {@code @OneToMany} 반대편이 있지만, 회사를
 * 볼 때마다 공고 전부를 끌고 오는 것은 <b>저장의 사정</b>이지 업무의 사정이 아니다.
 */
@Getter
public class Company {

    private final Long id;
    private final String name;
    private final String location;
    private final LocalDateTime createdAt;

    /** 새 회사. 아직 저장되지 않았으므로 식별자와 시각이 없다. */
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
