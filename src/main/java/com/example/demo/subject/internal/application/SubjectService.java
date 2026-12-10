package com.example.demo.subject.internal.application;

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

    public Page<Subject> findAll(Pageable pageable) {
        return subjects.findAll(pageable);
    }

    public Subject get(UUID id) {
        return subjects.findById(id).orElseThrow(() -> new NotFoundException("Subject not found: " + id));
    }

    @Override
    public boolean hasStudent(UUID subjectId, UUID studentId) {
        return get(subjectId).hasStudent(studentId);
    }

    @Transactional
    public Subject create(SubjectCommand command) {
        return subjects.save(prepare(null, command));
    }

    @Transactional
    public Subject update(UUID id, SubjectCommand command) {
        Subject subject = get(id);
        return subjects.save(prepare(subject.id(), command));
    }

    @Transactional
    public void delete(UUID id) {
        subjects.deleteById(get(id).id());
    }

    private Subject prepare(UUID id, SubjectCommand command) {
        UUID teacherId = command.teacherId();
        UserSummary teacher = users.findById(teacherId)
                .orElseThrow(() -> new NotFoundException("Teacher not found: " + teacherId));
        if (teacher.role() != UserRole.TEACHER) {
            throw new IllegalArgumentException("User " + teacherId + " is not a TEACHER");
        }

        Set<UUID> students = command.studentIds();
        if (students != null && !users.allExist(students)) {
            throw new NotFoundException("Some students do not exist");
        }

        return new Subject(id, command.name(), teacherId, students == null ? Set.of() : students);
    }
}
