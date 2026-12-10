package com.example.demo.grade.internal.application.port.out;

import com.example.demo.grade.internal.domain.Grade;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;
import java.util.UUID;

public interface GradeRepository {
    Page<Grade> findAll(Pageable pageable);

    Optional<Grade> findById(UUID id);

    Grade save(Grade grade);

    void deleteById(UUID id);
}
