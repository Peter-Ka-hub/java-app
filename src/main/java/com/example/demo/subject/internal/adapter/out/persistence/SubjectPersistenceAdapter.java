package com.example.demo.subject.internal.adapter.out.persistence;

import com.example.demo.subject.internal.application.port.out.SubjectRepository;
import com.example.demo.subject.internal.domain.Subject;
import com.example.demo.shared.Actor;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.HashSet;
import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
class SubjectPersistenceAdapter implements SubjectRepository {
    private final SubjectJpaRepository jpa;

    @Override
    public Page<Subject> findAll(Actor actor, Pageable pageable) {
        return jpa.findVisible(actor.schoolId(), actor.id(), actor.role().name(), pageable).map(SubjectPersistenceAdapter::toDomain);
    }

    @Override
    public Optional<Subject> findById(Actor actor, UUID id) {
        return jpa.findVisible(actor.schoolId(), actor.id(), actor.role().name(), id).map(SubjectPersistenceAdapter::toDomain);
    }

    @Override
    public Subject save(Subject subject) {
        boolean isNew = subject.id() == null;
        SubjectJpaEntity entity = isNew ? new SubjectJpaEntity() : jpa.getReferenceById(subject.id());
        entity.setName(subject.name());
        entity.setTeacherId(subject.teacherId());
        entity.setStudentIds(new HashSet<>(subject.studentIds()));
        return toDomain(isNew ? jpa.save(entity) : entity);
    }

    @Override
    public void deleteById(UUID id) {
        jpa.deleteById(id);
    }

    private static Subject toDomain(SubjectJpaEntity entity) {
        return new Subject(entity.getId(), entity.getName(), entity.getTeacherId(), entity.getStudentIds());
    }
}
