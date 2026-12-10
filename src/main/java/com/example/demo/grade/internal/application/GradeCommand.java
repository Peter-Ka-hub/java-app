package com.example.demo.grade.internal.application;

import com.example.demo.grade.internal.domain.Score;

import java.time.LocalDate;
import java.util.UUID;

public record GradeCommand(Score score, LocalDate dateOfScore, UUID studentId, UUID subjectId) {
}
