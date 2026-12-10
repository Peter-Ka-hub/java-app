package com.example.demo.school.internal.service;

import com.example.demo.school.internal.SchoolType;

import java.time.LocalDate;
import java.util.UUID;

public record SchoolData(UUID id, String name, LocalDate dateOfConstruction, SchoolType type, String address) {
}
