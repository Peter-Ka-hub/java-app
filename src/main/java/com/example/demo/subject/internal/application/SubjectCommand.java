package com.example.demo.subject.internal.application;

import java.util.Set;
import java.util.UUID;

public record SubjectCommand(String name, UUID teacherId, Set<UUID> studentIds) {
}
