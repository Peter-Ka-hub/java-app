package com.example.demo.grade.internal.application;

import com.example.demo.grade.internal.application.port.out.GradeRepository;
import com.example.demo.grade.internal.domain.Grade;
import com.example.demo.school.SchoolApi;
import com.example.demo.shared.Actor;
import com.example.demo.shared.NotFoundException;
import com.example.demo.subject.SubjectApi;
import com.example.demo.user.UserApi;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GradeService {
    private final GradeRepository grades;
    private final UserApi users;
    private final SchoolApi schools;
    private final SubjectApi subjects;

    public Page<Grade> findAll(Actor actor, Pageable pageable) {
        return grades.findAll(actor, pageable);
    }

    public Grade get(Actor actor, UUID id) {
        return grades.findById(actor, id).orElseThrow(() -> new NotFoundException("Grade not found: " + id));
    }

    @Transactional
    public Grade create(Actor actor, GradeCommand command) {
        schools.lock(actor.schoolId());
        return grades.save(prepare(actor, null, command));
    }

    @Transactional
    public Grade update(Actor actor, UUID id, GradeCommand command) {
        schools.lock(actor.schoolId());
        Grade grade = get(actor, id);
        return grades.save(prepare(actor, grade.id(), command));
    }

    @Transactional
    public void delete(Actor actor, UUID id) {
        schools.lock(actor.schoolId());
        grades.deleteById(get(actor, id).id());
    }

    private Grade prepare(Actor actor, UUID id, GradeCommand command) {
        if (!users.exists(command.studentId(), actor.schoolId())) {
            throw new NotFoundException("Student not found: " + command.studentId());
        }
        if (!subjects.hasStudent(actor, command.subjectId(), command.studentId())) {
            throw new IllegalArgumentException("Student is not enrolled in subject " + command.subjectId());
        }
        return Grade.forScoring(id, command.score(), command.dateOfScore(), command.studentId(), command.subjectId());
    }
}
