package com.example.demo.subject.internal.application;

import com.example.demo.shared.NotFoundException;
import com.example.demo.shared.Actor;
import com.example.demo.school.SchoolApi;
import com.example.demo.subject.internal.application.port.out.SubjectRepository;
import com.example.demo.subject.internal.domain.Subject;
import com.example.demo.user.UserApi;
import com.example.demo.user.UserRole;
import com.example.demo.user.UserSummary;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class SubjectServiceTest {
    private final Actor actor = new Actor(UUID.randomUUID(), UUID.randomUUID(), Actor.Role.ADMIN);
    private final SchoolApi schools = mock(SchoolApi.class);
    private final SubjectRepository subjects = mock(SubjectRepository.class);
    private final UserApi users = mock(UserApi.class);
    private final SubjectService service = new SubjectService(subjects, users, schools);
    private final UUID teacher = UUID.randomUUID();

    @Test
    void clearsMembershipWhenStudentIdsAreOmittedOnUpdate() {
        UUID subjectId = UUID.randomUUID();
        Subject expected = new Subject(subjectId, "Physics", teacher, Set.of());
        when(subjects.findById(actor, subjectId)).thenReturn(Optional.of(
                new Subject(subjectId, "Math", teacher, Set.of(UUID.randomUUID()))));
        when(users.findById(teacher, actor.schoolId())).thenReturn(Optional.of(new UserSummary(UserRole.TEACHER)));
        when(subjects.save(expected)).thenReturn(expected);

        assertThat(service.update(actor, subjectId, new SubjectCommand("Physics", teacher, null))).isEqualTo(expected);
    }

    @Test
    void rejectsATeacherWithALegacyNullRole() {
        when(users.findById(teacher, actor.schoolId())).thenReturn(Optional.of(new UserSummary(null)));

        assertThatThrownBy(() -> service.create(actor, new SubjectCommand("Math", teacher, Set.of())))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("User " + teacher + " is not a TEACHER");

        verifyNoInteractions(subjects);
    }

    @Test
    void rejectsUnknownStudentsWithoutSaving() {
        when(users.findById(teacher, actor.schoolId())).thenReturn(Optional.of(new UserSummary(UserRole.TEACHER)));

        assertThatThrownBy(() -> service.create(actor, new SubjectCommand("Math", teacher, Set.of(UUID.randomUUID()))))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Some students do not exist");

        verifyNoInteractions(subjects);
    }
}
