package com.example.demo.subject.internal.domain;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class SubjectTest {
    @Test
    void checksMembershipAgainstItsOwnSnapshotOfStudentIds() {
        UUID student = UUID.randomUUID();
        UUID other = UUID.randomUUID();
        var students = new HashSet<>(Set.of(student));
        var subject = new Subject(UUID.randomUUID(), "Math", UUID.randomUUID(), students);
        students.remove(student);
        students.add(other);

        assertThat(subject.hasStudent(student)).isTrue();
        assertThat(subject.hasStudent(other)).isFalse();
    }
}
