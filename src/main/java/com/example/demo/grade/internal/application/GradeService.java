package com.example.demo.grade.internal.application;

import com.example.demo.grade.internal.application.port.out.GradeRepository;
import com.example.demo.grade.internal.domain.Grade;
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
    private final SubjectApi subjects;

    public Page<Grade> findAll(Pageable pageable) {
        return grades.findAll(pageable);
    }

    public Grade get(UUID id) {
        return grades.findById(id).orElseThrow(() -> new NotFoundException("Grade not found: " + id));
    }

    @Transactional
    public Grade create(GradeCommand command) {
        return grades.save(prepare(null, command));
    }

    @Transactional
    public Grade update(UUID id, GradeCommand command) {
        Grade grade = get(id);
        return grades.save(prepare(grade.id(), command));
    }

    @Transactional
    public void delete(UUID id) {
        grades.deleteById(get(id).id());
    }

    private Grade prepare(UUID id, GradeCommand command) {
        if (!users.exists(command.studentId())) {
            throw new NotFoundException("Student not found: " + command.studentId());
        }
        if (!subjects.hasStudent(command.subjectId(), command.studentId())) {
            throw new IllegalArgumentException("Student is not enrolled in subject " + command.subjectId());
        }
        return Grade.forScoring(id, command.score(), command.dateOfScore(), command.studentId(), command.subjectId());
    }
}
