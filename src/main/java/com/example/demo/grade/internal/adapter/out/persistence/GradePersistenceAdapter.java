package com.example.demo.grade.internal.adapter.out.persistence;

import com.example.demo.grade.internal.application.port.out.GradeRepository;
import com.example.demo.grade.internal.domain.Grade;
import com.example.demo.shared.Actor;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
class GradePersistenceAdapter implements GradeRepository {
    private final GradeJpaRepository jpa;

    @Override
    public Page<Grade> findAll(Actor actor, Pageable pageable) {
        return jpa.findVisible(actor.schoolId(), actor.id(), actor.role().name(), pageable).map(GradePersistenceAdapter::toDomain);
    }

    @Override
    public Optional<Grade> findById(Actor actor, UUID id) {
        return jpa.findVisible(actor.schoolId(), actor.id(), actor.role().name(), id).map(GradePersistenceAdapter::toDomain);
    }

    @Override
    public Grade save(Grade grade) {
        boolean isNew = grade.id() == null;
        GradeJpaEntity entity = isNew ? new GradeJpaEntity() : jpa.getReferenceById(grade.id());
        entity.setScore(grade.score());
        entity.setDateOfScore(grade.dateOfScore());
        entity.setStudentId(grade.studentId());
        entity.setSubjectId(grade.subjectId());
        return toDomain(isNew ? jpa.save(entity) : entity);
    }

    @Override
    public void deleteById(UUID id) {
        jpa.deleteById(id);
    }

    private static Grade toDomain(GradeJpaEntity entity) {
        return new Grade(entity.getId(), entity.getScore(), entity.getDateOfScore(),
                entity.getStudentId(), entity.getSubjectId());
    }
}
