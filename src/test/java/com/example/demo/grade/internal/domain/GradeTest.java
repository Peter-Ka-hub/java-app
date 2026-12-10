package com.example.demo.grade.internal.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class GradeTest {
    private final UUID student = UUID.randomUUID();
    private final UUID subject = UUID.randomUUID();
    private final LocalDate date = LocalDate.of(2026, 9, 10);

    @ParameterizedTest
    @EnumSource(Score.class)
    void acceptsEveryScore(Score score) {
        UUID id = UUID.randomUUID();
        assertThat(Grade.forScoring(id, score, date, student, subject))
                .isEqualTo(new Grade(id, score, date, student, subject));
    }

    @Test
    void requiresAllFieldsForWrites() {
        assertThatNullPointerException().isThrownBy(() -> Grade.forScoring(null, null, date, student, subject));
        assertThatNullPointerException().isThrownBy(() -> Grade.forScoring(null, Score.A, null, student, subject));
        assertThatNullPointerException().isThrownBy(() -> Grade.forScoring(null, Score.A, date, null, subject));
        assertThatNullPointerException().isThrownBy(() -> Grade.forScoring(null, Score.A, date, student, null));
    }
}
