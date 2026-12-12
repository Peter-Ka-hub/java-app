package com.example.demo.grade.internal.adapter.out.persistence;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

interface GradeJpaRepository extends JpaRepository<GradeJpaEntity, UUID> {
    String VISIBLE = """
            FROM grade g
            JOIN app_user student ON student.id = g.student_id
            JOIN subject s ON s.id = g.subject_id
            JOIN app_user teacher ON teacher.id = s.teacher_id
            WHERE student.school_id = :school AND teacher.school_id = :school
              AND (:role = 'ADMIN' OR (:role = 'TEACHER' AND s.teacher_id = :actor)
                   OR (:role = 'STUDENT' AND g.student_id = :actor))
            """;

    @Query(value = "SELECT g.* " + VISIBLE + " ORDER BY g.id", countQuery = "SELECT count(*) " + VISIBLE,
            nativeQuery = true)
    Page<GradeJpaEntity> findVisible(UUID school, UUID actor, String role, Pageable page);

    @Query(value = "SELECT g.* " + VISIBLE + " AND g.id = :id", nativeQuery = true)
    Optional<GradeJpaEntity> findVisible(UUID school, UUID actor, String role, UUID id);
}
