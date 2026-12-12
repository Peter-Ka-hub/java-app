package com.example.demo.subject.internal.adapter.out.persistence;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

interface SubjectJpaRepository extends JpaRepository<SubjectJpaEntity, UUID> {
    String VISIBLE = """
            FROM subject s
            JOIN app_user teacher ON teacher.id = s.teacher_id
            WHERE teacher.school_id = :school
              AND (:role = 'ADMIN' OR (:role = 'TEACHER' AND s.teacher_id = :actor)
                   OR (:role = 'STUDENT' AND EXISTS (
                      SELECT 1 FROM subject_students membership
                      WHERE membership.subject_id = s.id AND membership.students_id = :actor)))
              AND NOT EXISTS (
                  SELECT 1 FROM subject_students membership
                  JOIN app_user student ON student.id = membership.students_id
                  WHERE membership.subject_id = s.id AND student.school_id IS DISTINCT FROM :school)
            """;

    @Query(value = "SELECT s.* " + VISIBLE + " ORDER BY s.id", countQuery = "SELECT count(*) " + VISIBLE,
            nativeQuery = true)
    Page<SubjectJpaEntity> findVisible(UUID school, UUID actor, String role, Pageable page);

    @Query(value = "SELECT s.* " + VISIBLE + " AND s.id = :id", nativeQuery = true)
    Optional<SubjectJpaEntity> findVisible(UUID school, UUID actor, String role, UUID id);
}
