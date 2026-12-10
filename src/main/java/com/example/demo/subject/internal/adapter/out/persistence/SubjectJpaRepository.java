package com.example.demo.subject.internal.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

interface SubjectJpaRepository extends JpaRepository<SubjectJpaEntity, UUID> {
}
