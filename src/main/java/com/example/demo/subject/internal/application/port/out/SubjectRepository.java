package com.example.demo.subject.internal.application.port.out;

import com.example.demo.subject.internal.domain.Subject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;
import java.util.UUID;

public interface SubjectRepository {
    Page<Subject> findAll(Pageable pageable);

    Optional<Subject> findById(UUID id);

    Subject save(Subject subject);

    void deleteById(UUID id);
}
