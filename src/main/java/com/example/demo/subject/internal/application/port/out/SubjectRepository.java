package com.example.demo.subject.internal.application.port.out;

import com.example.demo.subject.internal.domain.Subject;
import com.example.demo.shared.Actor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;
import java.util.UUID;

public interface SubjectRepository {
    Page<Subject> findAll(Actor actor, Pageable pageable);

    Optional<Subject> findById(Actor actor, UUID id);

    Subject save(Subject subject);

    void deleteById(UUID id);
}
