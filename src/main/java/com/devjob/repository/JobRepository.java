package com.devjob.repository;

import com.devjob.entity.JobEntity;
import com.devjob.domain.JobStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * 2.4절: Pageable을 받아 Page<JobEntity>를 반환하는 페이징 쿼리 메서드.
 */
public interface JobRepository extends JpaRepository<JobEntity, Long> {

    Page<JobEntity> findByStatus(JobStatus status, Pageable pageable);

    @Query(value = """
            SELECT j FROM JobEntity j
            JOIN FETCH j.company
            WHERE j.status = :status
            """,
            countQuery = "SELECT COUNT(j) FROM JobEntity j"
                    + " WHERE j.status = :status")
    Page<JobEntity> findByStatusWithCompany(@Param("status") JobStatus status, Pageable pageable);

    Page<JobEntity> findByTitleContaining(String title, Pageable pageable);

    @Query(value = """
            SELECT j FROM JobEntity j
            JOIN FETCH j.company c
            WHERE (:keyword IS NULL OR
                   LOWER(j.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(c.name) LIKE LOWER(CONCAT('%', :keyword, '%')))
              AND (:location IS NULL OR c.location = :location)
              AND j.status = 'OPEN'
            """,
            countQuery = """
                    SELECT COUNT(j) FROM JobEntity j
                    JOIN j.company c
                    WHERE (:keyword IS NULL OR
                           LOWER(j.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
                           OR LOWER(c.name) LIKE LOWER(CONCAT('%', :keyword, '%')))
                      AND (:location IS NULL OR c.location = :location)
                      AND j.status = 'OPEN'
                    """)
    Page<JobEntity> searchJobs(@Param("keyword") String keyword,
                               @Param("location") String location,
                               Pageable pageable);
}
