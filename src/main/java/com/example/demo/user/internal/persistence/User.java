package com.example.demo.user.internal.persistence;

import com.example.demo.user.UserRole;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;

import java.time.LocalDate;
import java.util.UUID;

@FieldDefaults(level = AccessLevel.PRIVATE)
@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "app_user")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    String firstName;
    String lastName;

    @Enumerated(EnumType.STRING)
    UserRole role;

    LocalDate dateOfBirth;
    String pesel;

    @Column(nullable = false, unique = true)
    String email;

    @Column(name = "school_id")
    UUID schoolId;

    String passwordHash;

    UUID authVersion;
}
