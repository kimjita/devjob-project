# DTO, Domain, Entity는 각각 무슨 일을 할까?

Spring Boot로 채용 공고 API를 만들면서 객체를 DTO, Domain, Entity 세 가지로 나눠 보았다. 이 글에서는 실제 코드를 바탕으로 각 객체의 역할을 정리한다. 이어서 DTO / Domain / Entity로 나누는 방식과 DTO / Entity로 나누는 방식의 장단점을 비교한다.

## 목차

1. [들어가며](#1-들어가며)
2. [전체 흐름 한눈에 보기](#2-전체-흐름-한눈에-보기)
3. [DTO: API와 주고받는 데이터](#3-dto-api와-주고받는-데이터)
   - [3-1. 요청 DTO](#3-1-요청-dto)
   - [3-2. 응답 DTO](#3-2-응답-dto)
   - [3-3. 공통 응답 형식](#3-3-공통-응답-형식)
4. [Domain: 비즈니스 규칙을 담는 객체](#4-domain-비즈니스-규칙을-담는-객체)
5. [Entity: DB 테이블과 매핑되는 객체](#5-entity-db-테이블과-매핑되는-객체)
6. [Mapper: 계층 사이의 변환 담당](#6-mapper-계층-사이의-변환-담당)
7. [3계층 구조와 2계층 구조 비교](#7-3계층-구조와-2계층-구조-비교)
   - [7-1. 2계층 구조란](#7-1-2계층-구조란)
   - [7-2. 항목별 비교](#7-2-항목별-비교)
   - [7-3. 공고 마감 기능으로 비교해 보기](#7-3-공고-마감-기능으로-비교해-보기)
8. [그래서 무엇을 선택할까](#8-그래서-무엇을-선택할까)
9. [마치며](#9-마치며)

---

## 1. 들어가며

처음 Spring을 배울 때는 Entity 하나를 만들어 Controller에서 그대로 반환하는 경우가 많다. 그런데 프로젝트가 커지면 다음과 같은 고민이 생긴다.

- API 응답에 DB 컬럼이 전부 노출되어도 괜찮을까?
- 비즈니스 규칙을 JPA 어노테이션이 잔뜩 붙은 클래스에 넣어도 될까?
- 화면이 바뀔 때마다 DB 클래스를 고쳐야 할까?

이런 고민을 해결하려고 객체를 **역할에 따라** 나눈다. 이 글에서 다루는 프로젝트는 채용 공고(`Job`)를 등록하고 조회하는 간단한 API다.

## 2. 전체 흐름 한눈에 보기

```
[HTTP JSON] ⇄ DTO ⇄ (Controller) ⇄ Domain ⇄ (Service) ⇄ Entity ⇄ [PostgreSQL]
              JobDtoMapper                 JobEntityMapper
```

| 객체 | 패키지 | 한 줄 요약 | 무엇과 함께 바뀌나 |
|---|---|---|---|
| DTO | `dto` | API로 주고받는 데이터 | API 스펙 |
| Domain | `domain` | 비즈니스 규칙과 행위 | 업무 규칙 |
| Entity | `entity` | DB 테이블과 1:1 매핑 | DB 스키마 |

핵심은 **바뀌는 이유가 다른 것끼리 분리한다**는 점이다.

## 3. DTO: API와 주고받는 데이터

DTO(Data Transfer Object)는 계층 사이, 특히 **클라이언트와 서버 사이에서 데이터를 옮기는 상자**다. 로직은 없고 데이터만 담는다. 이 프로젝트에서는 Java `record`로 만들어 값을 바꿀 수 없게 했다.

### 3-1. 요청 DTO

```java
public record JobCreateRequest(
        @NotBlank String title,
        @NotNull Long companyId,
        @Min(0) Integer salary,
        String description
) {
}
```

- `@NotBlank`, `@Min(0)` 같은 **입력 검증 규칙**을 여기에 둔다. Controller에서 `@Valid`를 붙이면 잘못된 요청은 Service까지 가지 않는다.
- `id`, `status`, `createdAt` 필드가 **없다**. 그래서 클라이언트가 id를 임의로 정하거나 상태를 `CLOSED`로 보내는 일을 처음부터 막을 수 있다.

### 3-2. 응답 DTO

```java
public record JobResponse(
        Long id,
        Long companyId,
        String title,
        String description,
        Integer salary,
        JobStatus status
) {
}
```

- 클라이언트에게 **공개할 필드만** 골랐다. `createdAt`, `updatedAt`은 내부 관리용이라 뺐다.
- 나중에 응답에 회사명을 추가하더라도 이 DTO만 바꾸면 된다. Domain과 Entity는 그대로다.

### 3-3. 공통 응답 형식

```java
public record ApiResponse<T>(
        boolean success,
        String message,
        T data
) {
    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(true, "success", data);
    }

    public static ApiResponse<Void> fail(String message) {
        return new ApiResponse<>(false, message, null);
    }
}
```

모든 API 응답을 같은 형식으로 감싼다. 그러면 프론트엔드는 응답 구조를 하나만 알면 된다. 전역 예외 처리(`@RestControllerAdvice`)에서도 `ApiResponse.fail(...)`을 그대로 사용한다.

## 4. Domain: 비즈니스 규칙을 담는 객체

```java
@Getter
public class Job {
    private final Long id;
    private final Long companyId;
    private String title;
    private String description;
    private Integer salary;
    private JobStatus status;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;

    // 공고를 내면 항상 OPEN 상태로 시작한다
    public static Job post(Long companyId, String title, String description, Integer salary) {
        return new Job(null, companyId, title, description, salary, JobStatus.OPEN, null, null);
    }

    // 공고를 마감한다
    public void close() {
        this.status = JobStatus.CLOSED;
    }

    public boolean isClosed() {
        return this.status == JobStatus.CLOSED;
    }

    // 생성자 생략
}
```

Domain 객체의 특징은 다음과 같다.

- **업무 규칙과 행위를 담는다.** "공고는 OPEN 상태로 시작한다", "마감하면 CLOSED가 된다" 같은 규칙이 메서드로 표현된다.
- **순수 자바 객체**다. Spring, JPA, 검증 어노테이션을 하나도 import하지 않는다. 그래서 DB나 웹 서버 없이도 단위 테스트를 할 수 있다.
- **캡슐화가 잘 되어 있다.** `@Setter`가 없어서 `job.setStatus(...)`처럼 아무 곳에서나 상태를 바꿀 수 없다. 상태는 `close()`처럼 의미 있는 메서드로만 바뀐다.

## 5. Entity: DB 테이블과 매핑되는 객체

```java
@Entity
@Table(name = "job")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PUBLIC)
@EntityListeners(AuditingEntityListener.class)
public class JobEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "company_id", nullable = false)
    private Long companyId;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    private Integer salary;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private JobStatus status = JobStatus.OPEN;

    @CreatedDate
    @Column(updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    private LocalDateTime updatedAt;
}
```

- **저장 방식**에 대한 정보만 담는다. 테이블 이름, 컬럼 길이, enum 저장 방식(`STRING`), id 생성 전략(`IDENTITY`) 등이다.
- `@CreatedDate`, `@LastModifiedDate` 같은 감사(Auditing) 기능도 영속성 계층의 관심사라서 여기에 둔다.
- JPA는 기본 생성자를 요구하고, 이 프로젝트에서는 매핑 편의를 위해 `@Setter`도 열어 두었다. 그래서 캡슐화가 약하다. 하지만 Domain과 분리되어 있으니 **이 약점이 비즈니스 로직 쪽으로 새지 않는다.**
- 컬럼 이름을 바꾸거나 인덱스를 추가하는 등 DB 스키마가 바뀌면 Entity만 바뀐다.

## 6. Mapper: 계층 사이의 변환 담당

객체를 나누면 변환 코드가 필요하다. 이 프로젝트는 MapStruct로 변환 코드를 자동 생성한다.

```java
@Mapper(componentModel = "spring")
public interface JobDtoMapper {
    JobResponse toResponse(Job job);
}

@Mapper(componentModel = "spring")
public interface JobEntityMapper {
    JobEntity toEntity(Job job);
    Job toDomain(JobEntity entity);
}
```

Controller에서는 이렇게 사용한다.

```java
@PostMapping
public ResponseEntity<ApiResponse<JobResponse>> create(@RequestBody @Valid JobCreateRequest request) {
    JobResponse job = mapper.toResponse(jobService.create(request));
    URI location = URI.create("/api/jobs/" + job.id());
    return ResponseEntity.created(location).body(ApiResponse.ok(job));
}
```

Service는 Domain(`Job`)을 반환하고, Controller가 이를 응답 DTO로 바꾼다. **Domain 객체는 HTTP 응답으로 직접 나가지 않는다.**

## 7. 3계층 구조와 2계층 구조 비교

### 7-1. 2계층 구조란

DTO / Entity 2계층 구조는 Domain을 따로 두지 않는다. `JobEntity`에 `close()` 같은 비즈니스 메서드를 직접 넣고, Service가 Entity를 바로 다룬다. Spring + JPA 프로젝트에서 가장 흔한 형태다.

```java
@Entity
public class JobEntity {
    // ... JPA 매핑 필드 ...

    public void close() {
        this.status = JobStatus.CLOSED;
    }
}
```

### 7-2. 항목별 비교

| 기준 | DTO / Domain / Entity | DTO / Entity |
|---|---|---|
| **관심사 분리** | 규칙(Domain)과 저장 방식(Entity)이 완전히 나뉜다. | 한 클래스에 JPA 어노테이션과 비즈니스 로직이 섞인다. |
| **캡슐화** | Domain은 setter와 기본 생성자 없이 깔끔하게 만들 수 있다. | JPA 때문에 기본 생성자가 필요하고 프록시 제약이 붙는다. |
| **테스트** | Domain은 순수 자바라서 빠른 단위 테스트가 쉽다. | Entity 단위 테스트도 가능하지만, 지연 로딩이나 연관관계가 끼면 DB 테스트가 필요해진다. |
| **기술 교체** | JPA를 MyBatis, JDBC, 외부 API로 바꿔도 Domain과 Service는 그대로다. | 영속성 기술을 바꾸면 비즈니스 로직까지 손대야 한다. |
| **코드량** | 클래스 3개, 매퍼 2개다. 필드 하나를 추가하면 여러 곳을 고쳐야 한다. | 클래스 2개, 매퍼 1개로 훨씬 적다. |
| **JPA 기능 활용** | 변경 감지(dirty checking)를 바로 쓸 수 없다. Domain을 바꾼 뒤 Entity로 다시 바꿔 저장해야 한다. 지연 로딩과 연관관계도 다루기 까다롭다. | 영속성 컨텍스트, 변경 감지, 지연 로딩을 그대로 쓴다. |
| **매핑 비용** | 변환이 두 번 일어나고, 매핑을 잘못 작성할 위험이 있다. MapStruct가 많이 줄여 준다. | 변환이 한 번이다. |
| **잘 맞는 상황** | 도메인 규칙이 복잡할 때, 헥사고날이나 클린 아키텍처를 쓸 때, 인프라가 바뀔 수 있는 장기 운영 서비스 | CRUD 위주의 단순한 도메인, 빠른 개발, 학습 프로젝트 |

### 7-3. 공고 마감 기능으로 비교해 보기

"공고 마감" 기능을 두 방식으로 만들어 보면 차이가 잘 보인다.

**3계층 구조**

```java
@Transactional
public void close(Long id) {
    JobEntity entity = jobRepository.findById(id).orElseThrow();
    Job job = entityMapper.toDomain(entity);   // Entity → Domain
    job.close();                               // 비즈니스 규칙 실행
    jobRepository.save(entityMapper.toEntity(job)); // Domain → Entity 후 저장
}
```

Domain에서 규칙을 실행한 뒤 다시 Entity로 바꿔 저장해야 한다. 이때 매핑에서 필드가 하나라도 빠지면 그 값이 `null`로 덮어써질 수 있으니 주의해야 한다.

**2계층 구조**

```java
@Transactional
public void close(Long id) {
    JobEntity job = jobRepository.findById(id).orElseThrow();
    job.close(); // 트랜잭션이 끝날 때 변경 감지로 UPDATE 실행
}
```

트랜잭션 안에서 메서드 하나만 호출하면 JPA가 알아서 UPDATE를 실행한다. 훨씬 간결하다.

## 8. 그래서 무엇을 선택할까

정답은 없고 **도메인의 복잡도**에 따라 달라진다.

- 지금 `Job`의 규칙은 "OPEN으로 시작", "마감하면 CLOSED" 정도로 단순하다. 솔직히 이 규모라면 **2계층으로도 충분하다.**
- 실무에서는 보통 2계층으로 시작한다. 도메인 로직이 커지거나 JPA에 대한 의존이 문제가 될 때 Domain을 분리하는 경우가 많다.
- 그래도 3계층 구조를 한 번 직접 만들어 보면 **"이 코드는 왜 여기에 있어야 하는가"**를 계층마다 고민하게 된다. 학습 목적으로는 충분히 가치 있는 연습이다.

## 9. 마치며

정리하면 다음과 같다.

- **DTO**는 API 스펙을, **Domain**은 업무 규칙을, **Entity**는 DB 스키마를 책임진다.
- 세 가지로 나누면 변경의 이유가 분리되고 테스트가 쉬워진다. 대신 코드량과 매핑 비용이 늘고, JPA의 편의 기능을 그대로 쓰기 어렵다.
- 둘로 나누면 간결하고 JPA를 최대한 활용할 수 있다. 대신 비즈니스 로직이 영속성 기술과 섞인다.

구조는 목적이 아니라 수단이다. 지금 프로젝트의 복잡도에 맞는 구조를 고르고, 필요할 때 나누면 된다.
