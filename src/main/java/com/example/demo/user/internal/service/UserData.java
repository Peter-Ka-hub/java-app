package com.example.demo.user.internal.service;

import com.example.demo.user.UserRole;

import java.time.LocalDate;
import java.util.UUID;

public record UserData(UUID id, String firstName, String lastName, UserRole role, LocalDate dateOfBirth,
                       String email, UUID schoolId) {
}
