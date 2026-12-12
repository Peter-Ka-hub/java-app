package com.example.demo.shared;

import java.util.UUID;

public record Actor(UUID id, UUID schoolId, Role role) {
    public enum Role {
        ADMIN, TEACHER, STUDENT
    }

    public boolean isStudent() {
        return role == Role.STUDENT;
    }
}
