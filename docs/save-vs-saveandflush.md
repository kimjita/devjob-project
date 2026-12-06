# save()와 saveAndFlush()는 무엇이 다를까?

채용 공고 API의 `JobServiceImpl.update()` 메서드를 한 줄씩 따라가며 수정 요청이 DB에 반영되는 과정을 정리한다. 특히 `save()` 대신 `saveAndFlush()`를 쓴 이유를 실행 순서와 실험 결과로 확인한다.

## 목차

1. [들어가며](#1-들어가며)
2. [예제 코드 살펴보기](#2-예제-코드-살펴보기)
   - [2-1. update 메서드](#2-1-update-메서드)
   - [2-2. 함께 보는 클래스](#2-2-함께-보는-클래스)
3. [update 메서드의 실행 과정](#3-update-메서드의-실행-과정)
   - [3-1. 트랜잭션 시작](#3-1-트랜잭션-시작)
   - [3-2. 공고 조회와 Domain 변환](#3-2-공고-조회와-domain-변환)
   - [3-3. Domain에서 값 변경](#3-3-domain에서-값-변경)
   - [3-4. Domain을 다시 Entity로 변환](#3-4-domain을-다시-entity로-변환)
   - [3-5. saveAndFlush 호출](#3-5-saveandflush-호출)
   - [3-6. 결과 반환과 커밋](#3-6-결과-반환과-커밋)
4. [save와 saveAndFlush의 내부 동작](#4-save와-saveandflush의-내부-동작)
   - [4-1. Spring Data JPA 구현 코드](#4-1-spring-data-jpa-구현-코드)
   - [4-2. save는 persist와 merge 중 하나를 고른다](#4-2-save는-persist와-merge-중-하나를-고른다)
   - [4-3. merge는 값을 복사한다](#4-3-merge는-값을-복사한다)
   - [4-4. flush는 언제 일어나나](#4-4-flush는-언제-일어나나)
5. [save로 바꾸면 무엇이 달라질까](#5-save로-바꾸면-무엇이-달라질까)
   - [5-1. 실행 순서 비교](#5-1-실행-순서-비교)
   - [5-2. 응답의 updatedAt이 수정 전 시각이 된다](#5-2-응답의-updatedat이-수정-전-시각이-된다)
   - [5-3. 예외가 발생하는 시점이 달라진다](#5-3-예외가-발생하는-시점이-달라진다)
6. [실험으로 확인하기](#6-실험으로-확인하기)
   - [6-1. 실험 코드](#6-1-실험-코드)
   - [6-2. 실험 결과](#6-2-실험-결과)
7. [자주 하는 오해](#7-자주-하는-오해)
   - [7-1. saveAndFlush는 커밋이 아니다](#7-1-saveandflush는-커밋이-아니다)
   - [7-2. 값이 같으면 UPDATE는 실행되지 않는다](#7-2-값이-같으면-update는-실행되지-않는다)
   - [7-3. merge는 모든 필드를 덮어쓴다](#7-3-merge는-모든-필드를-덮어쓴다)
8. [정리](#8-정리)

---

## 1. 들어가며

JPA로 엔티티를 수정하는 코드를 보면 `save()`를 쓰는 곳도 있고 `saveAndFlush()`를 쓰는 곳도 있다. 둘 다 결과적으로 DB에 UPDATE가 실행되니 차이가 없어 보인다. 하지만 **UPDATE가 실행되는 시점**이 다르고, 그 차이 때문에 API 응답 값이 달라질 수 있다.

이 글에서 다루는 프로젝트는 객체를 DTO, Domain, Entity로 나눈 구조다. Service는 Entity를 Domain으로 바꿔 비즈니스 규칙을 실행하고, 다시 Entity로 바꿔 저장한다. 이 구조에서 `saveAndFlush()`가 왜 필요했는지 따라가 본다.

## 2. 예제 코드 살펴보기

### 2-1. update 메서드

```java
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class JobServiceImpl implements JobService {

    private final JobRepository jobRepository;

    @Transactional
    @Override
    public Job update(Long id, JobUpdateRequest req) {
        Job job = jobRepository.findById(id)                                         // ①
                .map(JobEntityMapper::toDomain)                                      // ②
                .orElseThrow(() -> new BusinessException(ErrorCode.JOB_NOT_FOUND));  // ③
        job.update(req.title(), req.description(), req.salary());                   // ④
        JobEntity saved = jobRepository.saveAndFlush(JobEntityMapper.toEntity(job)); // ⑤ ⑥
        return JobEntityMapper.toDomain(saved);                                      // ⑦
    }
}
```

### 2-2. 함께 보는 클래스

**Domain: `Job`**

JPA를 전혀 모르는 순수 자바 객체다. 값 변경은 `update()` 메서드로만 할 수 있다.

```java
@Getter
public class Job {
    private final Long id;
    private final Company company;
    private String title;
    private String description;
    private Integer salary;
    private JobStatus status;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;

    public void update(String title, String description, Integer salary) {
        this.title = title;
        this.description = description;
        this.salary = salary;
    }
}
```

**Entity: `JobEntity`**

DB 테이블과 매핑된다. `updatedAt`은 JPA Auditing이 자동으로 채운다.

```java
@Entity
@EntityListeners(AuditingEntityListener.class)
public class JobEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "company_id", nullable = false)
    private CompanyEntity company;

    // title, description, salary, status ...

    @CreatedDate
    @Column(updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    private LocalDateTime updatedAt;
}
```

**Mapper: `JobEntityMapper`**

Domain과 Entity를 서로 바꾼다. `toEntity()`는 항상 `new JobEntity(...)`로 **새 인스턴스**를 만든다는 점을 기억해 두자.

```java
public static JobEntity toEntity(Job j) {
    return new JobEntity(j.getId(), toEntity(j.getCompany()), j.getTitle(),
            j.getDescription(), j.getSalary(), j.getStatus(), j.getCreatedAt(),
            j.getUpdatedAt());
}
```

## 3. update 메서드의 실행 과정

### 3-1. 트랜잭션 시작

클래스에는 `@Transactional(readOnly = true)`가 붙어 있지만 메서드에 붙은 `@Transactional`이 우선한다. 그래서 `update()`는 **쓰기 가능한 트랜잭션**에서 실행되고, 영속성 컨텍스트가 하나 열린다.

### 3-2. 공고 조회와 Domain 변환

**① `findById(id)`**

- `SELECT ... FROM job WHERE id = ?`가 실행된다.
- 조회된 `JobEntity`는 영속성 컨텍스트가 관리하는 **영속 상태**가 된다. 이때 변경 감지에 쓸 **스냅샷**(조회 시점의 값)도 함께 저장된다.
- `company`는 `LAZY`라서 실제 회사 대신 프록시가 들어 있다.

**② `toDomain()`**

- `JobEntity`의 값을 새 `Job` 객체로 복사한다.
- 회사를 변환하면서 `getName()`을 호출하는 순간 프록시가 초기화된다. 그래서 `SELECT ... FROM company WHERE id = ?`가 한 번 더 실행된다.

**③ 공고가 없을 때**

`BusinessException(JOB_NOT_FOUND)`가 발생하고 트랜잭션은 롤백된다. 전역 예외 처리기가 이 예외를 받아 404로 응답한다.

### 3-3. Domain에서 값 변경

**④ `job.update(...)`**

Domain 객체의 `title`, `description`, `salary`만 바뀐다. 영속성 컨텍스트가 관리하는 `JobEntity`는 **아직 그대로**다. Domain은 JPA와 분리되어 있으므로 여기서는 변경 감지 대상이 아니다.

### 3-4. Domain을 다시 Entity로 변환

**⑤ `toEntity(job)`**

`new JobEntity(...)`로 새 인스턴스를 만든다. id는 기존 값을 그대로 갖고 있지만, 영속성 컨텍스트는 이 객체를 모른다. 즉 **준영속(detached) 상태**와 같다.

이 시점에 메모리에는 같은 id를 가진 `JobEntity`가 두 개 있다.

| 객체 | 상태 | 값 |
|---|---|---|
| ①에서 조회한 엔티티 | 영속 | 수정 전 값 |
| ⑤에서 새로 만든 엔티티 | 준영속 | 수정 후 값 |

### 3-5. saveAndFlush 호출

**⑥ `saveAndFlush(entity)`**

내부에서 두 단계가 순서대로 일어난다.

1. **save → merge**
   - id가 있으므로 새 엔티티가 아니라고 판단하고 `em.merge()`를 호출한다.
   - 같은 id의 엔티티가 이미 영속성 컨텍스트에 있으므로 **추가 SELECT 없이** 넘겨받은 객체의 값을 영속 엔티티에 복사한다.
   - 반환값은 ⑤에서 넘긴 객체가 아니라 **①에서 조회한 영속 엔티티**다.
2. **flush**
   - 변경 감지가 스냅샷과 현재 값을 비교해 `title`, `description`, `salary`가 바뀐 것을 찾는다.
   - UPDATE 직전에 `AuditingEntityListener`의 `@PreUpdate`가 실행되어 `updatedAt`을 현재 시각으로 바꾼다.
   - UPDATE 쿼리가 DB로 전송된다. `createdAt`은 `updatable = false`라서 SET 절에서 빠진다.

```sql
update job
set company_id=?, description=?, salary=?, status=?, title=?, updated_at=?
where id=?
```

### 3-6. 결과 반환과 커밋

**⑦ `toDomain(saved)`**

`saved`는 flush를 거친 영속 엔티티라서 **새 `updatedAt`이 들어 있다.** 이 값을 Domain으로 복사해 반환한다. Controller는 이 `Job`을 응답 DTO로 바꾼다.

메서드가 끝나면 트랜잭션이 커밋된다. 커밋 직전에도 flush가 한 번 더 일어나지만, 이미 반영했으므로 바뀐 값이 없어 추가 SQL은 없다.

전체 흐름을 그림으로 보면 다음과 같다.

```
트랜잭션 시작
 │
 ├─ ① findById ───────────── SELECT job        (영속 엔티티 + 스냅샷)
 ├─ ② toDomain ───────────── SELECT company    (LAZY 프록시 초기화)
 ├─ ④ job.update()                             (Domain만 변경)
 ├─ ⑤ toEntity()                               (준영속 엔티티 생성)
 ├─ ⑥ saveAndFlush
 │     ├─ merge                                (영속 엔티티에 값 복사)
 │     └─ flush ──── @PreUpdate → UPDATE job  (updatedAt 갱신)
 ├─ ⑦ toDomain(saved)                          (새 updatedAt 포함)
 │
트랜잭션 커밋                                    (추가 SQL 없음)
```

## 4. save와 saveAndFlush의 내부 동작

### 4-1. Spring Data JPA 구현 코드

`JpaRepository`의 기본 구현체인 `SimpleJpaRepository`를 보면 두 메서드의 차이가 바로 보인다. 핵심만 줄이면 다음과 같다.

```java
@Transactional
public <S extends T> S save(S entity) {
    if (entityInformation.isNew(entity)) {
        entityManager.persist(entity);
        return entity;
    } else {
        return entityManager.merge(entity);
    }
}

@Transactional
public <S extends T> S saveAndFlush(S entity) {
    S result = save(entity);
    flush();
    return result;
}
```

`saveAndFlush()`는 **`save()`를 호출한 뒤 `flush()`를 한 번 더 부르는 것**이 전부다.

### 4-2. save는 persist와 merge 중 하나를 고른다

`isNew()`는 기본적으로 id 값을 보고 판단한다. id가 `Long` 같은 래퍼 타입이면 `null`일 때 새 엔티티로 본다.

| 상황 | isNew | 호출되는 메서드 |
|---|---|---|
| 공고 등록 (`id == null`) | true | `persist()` |
| 공고 수정 (`id != null`) | false | `merge()` |

`update()`에서는 ⑤에서 만든 엔티티가 기존 id를 갖고 있으므로 `merge()`가 호출된다.

### 4-3. merge는 값을 복사한다

`merge()`는 넘겨받은 객체 자체를 영속 상태로 만들지 **않는다.** 대신 다음과 같이 동작한다.

1. 같은 id의 영속 엔티티를 찾는다. 영속성 컨텍스트에 없으면 DB에서 조회한다.
2. 넘겨받은 객체의 값을 그 영속 엔티티에 **복사**한다.
3. **영속 엔티티를 반환**한다.

그래서 `merge()`의 반환값을 써야 한다. ⑤에서 넘긴 객체는 merge 뒤에도 여전히 준영속 상태라서 flush 때 `updatedAt`이 바뀌지 않는다.

### 4-4. flush는 언제 일어나나

flush는 **영속성 컨텍스트의 변경 내용을 DB에 SQL로 보내는 작업**이다. 다음 세 경우에 일어난다.

- `em.flush()`를 직접 호출할 때 (`saveAndFlush()`가 여기에 해당한다)
- 트랜잭션이 커밋될 때
- JPQL 쿼리를 실행하기 직전 (기본 플러시 모드가 `AUTO`일 때)

`save()`만 호출하면 merge까지만 하고 끝난다. **UPDATE는 커밋 시점, 즉 메서드가 끝난 뒤로 미뤄진다.**

## 5. save로 바꾸면 무엇이 달라질까

### 5-1. 실행 순서 비교

⑥을 `save()`로 바꿨다고 가정하고 두 방식을 나란히 놓아 보자.

| 단계 | `saveAndFlush()` | `save()` |
|---|---|---|
| ⑥ 호출 | merge → **flush** → `@PreUpdate` → UPDATE | merge만 실행 |
| ⑦ `toDomain(saved)` | 새 `updatedAt` 복사 | **이전 `updatedAt`** 복사 |
| 메서드 종료 후 커밋 | 바뀐 값이 없어 SQL 없음 | flush → `@PreUpdate` → UPDATE |
| DB에 저장된 `updatedAt` | 새 시각 | 새 시각 |
| API 응답의 `updatedAt` | 새 시각 | **수정 전 시각** |

DB에는 둘 다 올바르게 저장된다. 차이는 **메서드가 반환하는 값**에 있다.

### 5-2. 응답의 updatedAt이 수정 전 시각이 된다

`save()`를 쓰면 ⑦에서 Domain으로 복사하는 순간 `@PreUpdate`가 아직 실행되지 않은 상태다. 그래서 반환된 `Job`에는 수정 전 `updatedAt`이 담긴다. 커밋할 때 영속 엔티티의 `updatedAt`은 바뀌지만, 이미 복사해 둔 Domain 객체에는 반영되지 않는다.

이 프로젝트의 `JobResponse`는 `updatedAt`을 포함한다. 클라이언트가 수정 요청을 보냈는데 응답의 수정 시각이 이전 값이라면 혼란스럽다. 그래서 **flush를 즉시 실행해 `@PreUpdate`를 먼저 돌린 뒤** Domain으로 변환한 것이다.

> Entity를 그대로 반환하는 2계층 구조라면 커밋 후에 같은 객체의 `updatedAt`이 바뀌니 큰 문제가 없을 수 있다. 하지만 이 프로젝트처럼 **flush 전에 값을 다른 객체로 복사하는 구조**에서는 복사 시점이 중요해진다.

### 5-3. 예외가 발생하는 시점이 달라진다

DB 제약 조건 위반은 SQL이 실행될 때 발견된다. 예를 들어 `title` 컬럼은 `length = 200`인데 요청 DTO에는 길이 검증이 없다. 201자 제목이 들어오면 DB에서 오류가 난다.

| 방식 | 오류가 발생하는 위치 |
|---|---|
| `saveAndFlush()` | ⑥ 줄, 즉 **메서드 안** |
| `save()` | 메서드가 끝난 뒤 **커밋 단계** |

`save()`를 쓰면 오류가 Service 메서드 밖에서 터진다. 그래서 메서드 안에서 `try-catch`로 잡아 비즈니스 예외로 바꿀 수 없다. 로그의 스택 트레이스도 Service 코드가 아니라 트랜잭션 처리 코드를 가리켜서 원인을 찾기 어렵다.

## 6. 실험으로 확인하기

### 6-1. 실험 코드

`@SpringBootTest`에 `@Transactional`을 붙여 테스트가 끝나면 롤백되게 했다. 커밋 시점의 flush는 `em.flush()`를 직접 호출해 흉내 냈다.

```java
@SpringBootTest
@Transactional
class UpdateFlushExperimentTest {

    @Test
    void withSave() {
        Long id = prepare(); // 회사와 공고를 저장하고 em.clear()

        Job job = jobRepository.findById(id).map(JobEntityMapper::toDomain).orElseThrow();
        LocalDateTime before = job.getUpdatedAt();
        job.update("new", "desc2", 200);

        System.out.println("##### call save()");
        JobEntity saved = jobRepository.save(JobEntityMapper.toEntity(job));
        System.out.println("##### save() returned");

        Job result = JobEntityMapper.toDomain(saved);
        System.out.println("##### sameAsBefore=" + before.equals(result.getUpdatedAt()));

        em.flush(); // 커밋 시점의 flush
        System.out.println("##### entity=" + saved.getUpdatedAt() + " result=" + result.getUpdatedAt());
    }

    @Test
    void withSaveAndFlush() {
        Long id = prepare();
        LocalDateTime before = jobRepository.findById(id).orElseThrow().getUpdatedAt();
        em.clear();

        Job result = jobService.update(id, new JobUpdateRequest("new", "desc2", 200));
        System.out.println("##### sameAsBefore=" + before.equals(result.getUpdatedAt()));
    }
}
```

### 6-2. 실험 결과

**`save()`를 쓴 경우**

```
##### call save()
##### save() returned                     ← SQL이 하나도 실행되지 않았다
##### before=20:38:54.033852 result=20:38:54.033852 sameAsBefore=true
Hibernate: update job set ... where id=?  ← em.flush() 때 UPDATE 실행
##### entity=20:38:54.113528 result=20:38:54.033852
```

- `save()` 호출 전후로 **SQL이 실행되지 않았다.** merge만 일어났다.
- 반환된 Domain의 `updatedAt`은 수정 전 값과 **같다.**
- flush 후 영속 엔티티의 `updatedAt`은 바뀌었지만, 이미 복사한 Domain 객체는 그대로다.

**`saveAndFlush()`를 쓴 경우 (`jobService.update()` 호출)**

```
Hibernate: select ... from job where id=?
Hibernate: select ... from company where id=?
Hibernate: update job set company_id=?, description=?, salary=?, status=?, title=?, updated_at=? where id=?
##### before=20:39:07.847997 result=20:39:07.943232 sameAsBefore=false
```

- 메서드 안에서 SELECT 2번과 UPDATE 1번이 실행됐다.
- merge 때 추가 SELECT는 없었다. 같은 id의 엔티티가 이미 영속성 컨텍스트에 있었기 때문이다.
- 반환된 Domain에 **새 `updatedAt`이 들어 있다.**

## 7. 자주 하는 오해

### 7-1. saveAndFlush는 커밋이 아니다

flush는 SQL을 DB에 **보내는 것**이지 트랜잭션을 **확정하는 것**이 아니다. `saveAndFlush()` 뒤에 예외가 발생하면 이미 실행된 UPDATE도 함께 롤백된다. 다른 트랜잭션에서는 커밋 전까지 바뀐 값이 보이지 않는다.

### 7-2. 값이 같으면 UPDATE는 실행되지 않는다

기존과 똑같은 값으로 수정 요청을 보내면 변경 감지가 차이를 찾지 못한다. 실험에서도 `saveAndFlush()`를 호출했지만 SELECT 2번만 실행되고 UPDATE는 실행되지 않았다. `@PreUpdate`도 실행되지 않으므로 `updatedAt`은 바뀌지 않는다.

### 7-3. merge는 모든 필드를 덮어쓴다

merge는 넘겨받은 객체의 **모든 필드**를 영속 엔티티에 복사한다. Domain이나 Mapper에서 필드 하나를 빠뜨리면 그 값은 `null`로 덮어써진다. 새 필드를 추가할 때는 `Job`, `JobEntity`, `JobEntityMapper`를 함께 확인해야 한다.

## 8. 정리

- `saveAndFlush()`는 `save()`를 호출한 뒤 `flush()`를 한 번 더 부르는 메서드다.
- id가 있는 엔티티를 `save()`하면 `merge()`가 호출된다. merge는 값을 영속 엔티티에 복사하고 그 영속 엔티티를 반환한다.
- `save()`만 쓰면 UPDATE와 `@PreUpdate`는 커밋 시점으로 미뤄진다. `saveAndFlush()`를 쓰면 메서드 안에서 즉시 실행된다.
- 이 프로젝트처럼 저장 직후 Entity를 Domain으로 복사해 반환하는 구조에서는, `save()`를 쓰면 응답의 `updatedAt`이 수정 전 시각이 된다. 그래서 `saveAndFlush()`가 필요하다.
- flush를 앞당기면 DB 오류도 메서드 안에서 발생하므로 예외를 다루기 쉬워진다.
- flush는 커밋이 아니다. 트랜잭션이 롤백되면 flush한 내용도 함께 취소된다.
