package com.example.demo.grade.internal.application;

import com.example.demo.grade.internal.application.port.out.GradeRepository;
import com.example.demo.grade.internal.domain.Grade;
import com.example.demo.grade.internal.domain.Score;
import com.example.demo.shared.NotFoundException;
import com.example.demo.shared.Actor;
import com.example.demo.school.SchoolApi;
import com.example.demo.subject.SubjectApi;
import com.example.demo.user.UserApi;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class GradeServiceTest {
    private final Actor actor = new Actor(UUID.randomUUID(), UUID.randomUUID(), Actor.Role.ADMIN);
    private final SchoolApi schools = mock(SchoolApi.class);
    private final GradeRepository grades = mock(GradeRepository.class);
    private final UserApi users = mock(UserApi.class);
    private final SubjectApi subjects = mock(SubjectApi.class);
    private final GradeService service = new GradeService(grades, users, schools, subjects);
    private final UUID student = UUID.randomUUID();
    private final UUID subject = UUID.randomUUID();
    private final LocalDate date = LocalDate.of(2026, 9, 10);
    private final GradeCommand command = new GradeCommand(Score.B, date, student, subject);

    @Test
    void createsUsingTheIdAssignedByPersistence() {
        Grade saved = new Grade(UUID.randomUUID(), Score.B, date, student, subject);
        when(users.exists(student, actor.schoolId())).thenReturn(true);
        when(subjects.hasStudent(actor, subject, student)).thenReturn(true);
        when(grades.save(new Grade(null, Score.B, date, student, subject))).thenReturn(saved);

        assertThat(service.create(actor, command)).isEqualTo(saved);
    }

    @Test
    void replacesAllFieldsOfTheExistingGrade() {
        UUID id = UUID.randomUUID();
        Grade updated = new Grade(id, Score.B, date, student, subject);
        when(grades.findById(actor, id)).thenReturn(Optional.of(
                new Grade(id, Score.A, date.minusDays(1), UUID.randomUUID(), UUID.randomUUID())));
        when(users.exists(student, actor.schoolId())).thenReturn(true);
        when(subjects.hasStudent(actor, subject, student)).thenReturn(true);
        when(grades.save(updated)).thenReturn(updated);

        assertThat(service.update(actor, id, command)).isEqualTo(updated);
    }

    @Test
    void checksForTheStudentBeforeLookingUpTheSubject() {
        assertThatThrownBy(() -> service.create(actor, command))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Student not found: " + student);

        verifyNoInteractions(subjects, grades);
    }

    @Test
    void rejectsUnenrolledStudentsWithoutSaving() {
        when(users.exists(student, actor.schoolId())).thenReturn(true);

        assertThatThrownBy(() -> service.create(actor, command))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Student is not enrolled in subject " + subject);

        verifyNoInteractions(grades);
    }
}
