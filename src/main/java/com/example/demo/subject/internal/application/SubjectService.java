package com.example.demo.subject.internal.application;

import com.example.demo.school.SchoolApi;
import com.example.demo.shared.Actor;
import com.example.demo.shared.NotFoundException;
import com.example.demo.subject.SubjectApi;
import com.example.demo.subject.internal.application.port.out.SubjectRepository;
import com.example.demo.subject.internal.domain.Subject;
import com.example.demo.user.UserApi;
import com.example.demo.user.UserRole;
import com.example.demo.user.UserSummary;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SubjectService implements SubjectApi {
    private final SubjectRepository subjects;
    private final UserApi users;
    private final SchoolApi schools;

    public Page<Subject> findAll(Actor actor, Pageable pageable) {
        return subjects.findAll(actor, pageable);
    }

    public Subject get(Actor actor, UUID id) {
        return subjects.findById(actor, id).orElseThrow(() -> new NotFoundException("Subject not found: " + id));
    }

    @Override
    public boolean hasStudent(Actor actor, UUID subjectId, UUID studentId) {
        return get(actor, subjectId).hasStudent(studentId);
    }

    @Transactional
    public Subject create(Actor actor, SubjectCommand command) {
        schools.lock(actor.schoolId());
        return subjects.save(prepare(actor, null, command));
    }

    @Transactional
    public Subject update(Actor actor, UUID id, SubjectCommand command) {
        schools.lock(actor.schoolId());
        Subject subject = get(actor, id);
        return subjects.save(prepare(actor, subject.id(), command));
    }

    @Transactional
    public void delete(Actor actor, UUID id) {
        schools.lock(actor.schoolId());
        subjects.deleteById(get(actor, id).id());
    }

    private Subject prepare(Actor actor, UUID id, SubjectCommand command) {
        UUID teacherId = command.teacherId();
        UserSummary teacher = users.findById(teacherId, actor.schoolId())
                .orElseThrow(() -> new NotFoundException("Teacher not found: " + teacherId));
        if (teacher.role() != UserRole.TEACHER) {
            throw new IllegalArgumentException("User " + teacherId + " is not a TEACHER");
        }

        Set<UUID> students = command.studentIds();
        if (students != null && !users.allExist(students, actor.schoolId())) {
            throw new NotFoundException("Some students do not exist");
        }

        return new Subject(id, command.name(), teacherId, students == null ? Set.of() : students);
    }
}
