package com.example.demo.subject.internal.domain;

import java.util.Set;
import java.util.UUID;

public record Subject(UUID id, String name, UUID teacherId, Set<UUID> studentIds) {
    public Subject {
        studentIds = Set.copyOf(studentIds);
    }

    public boolean hasStudent(UUID studentId) {
        return studentIds.contains(studentId);
    }
}
