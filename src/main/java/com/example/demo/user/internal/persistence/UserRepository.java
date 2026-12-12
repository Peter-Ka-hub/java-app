package com.example.demo.user.internal.persistence;

import com.example.demo.user.UserRole;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {
    String VISIBLE = """
            FROM app_user u
            WHERE u.school_id = :school
              AND (:role = 'ADMIN' OR u.id = :actor
                   OR (:role = 'TEACHER' AND u.role = 'STUDENT' AND EXISTS (
                       SELECT 1 FROM subject_students membership
                       JOIN subject s ON s.id = membership.subject_id
                       WHERE membership.students_id = u.id AND s.teacher_id = :actor)))
            """;

    Optional<User> findByEmail(String email);

    Optional<User> findByIdAndSchoolId(UUID id, UUID schoolId);

    boolean existsByIdAndSchoolId(UUID id, UUID schoolId);

    boolean existsBySchoolIdAndRoleAndPasswordHashIsNotNull(UUID schoolId, UserRole role);

    long countByIdInAndSchoolId(Collection<UUID> ids, UUID schoolId);

    @Query(value = "SELECT u.* " + VISIBLE + " ORDER BY u.id", countQuery = "SELECT count(*) " + VISIBLE,
            nativeQuery = true)
    Page<User> findVisible(UUID school, UUID actor, String role, Pageable page);

    @Query(value = "SELECT u.* " + VISIBLE + " AND u.id = :id", nativeQuery = true)
    Optional<User> findVisible(UUID school, UUID actor, String role, UUID id);
}
