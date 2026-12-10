package com.example.demo.grade.internal.domain;

import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

public record Grade(UUID id, Score score, LocalDate dateOfScore, UUID studentId, UUID subjectId) {
    // Existing rows can contain null values. Only new grades and updates require all fields.
    public static Grade forScoring(UUID id, Score score, LocalDate dateOfScore, UUID studentId, UUID subjectId) {
        return new Grade(id, Objects.requireNonNull(score), Objects.requireNonNull(dateOfScore),
                Objects.requireNonNull(studentId), Objects.requireNonNull(subjectId));
    }
}
