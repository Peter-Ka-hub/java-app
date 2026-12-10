package com.example.demo.grade.internal.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

interface GradeJpaRepository extends JpaRepository<GradeJpaEntity, UUID> {
}
