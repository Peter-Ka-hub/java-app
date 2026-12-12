package com.example.demo.user.internal.security;

import com.example.demo.school.SchoolApi;
import com.example.demo.user.UserRole;
import com.example.demo.user.internal.persistence.User;
import com.example.demo.user.internal.persistence.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnNotWebApplication;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Component
@ConditionalOnNotWebApplication
@ConditionalOnProperty(name = "app.bootstrap.enabled", havingValue = "true")
class AdminBootstrap implements ApplicationRunner {
    private final SchoolApi schools;
    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final UUID schoolId;
    private final String email;
    private final String password;

    AdminBootstrap(SchoolApi schools, UserRepository users, PasswordEncoder passwords,
                   @Value("${BOOTSTRAP_SCHOOL_ID}") UUID schoolId,
                   @Value("${BOOTSTRAP_ADMIN_EMAIL}") String email,
                   @Value("${BOOTSTRAP_ADMIN_PASSWORD}") String password) {
        this.schools = schools;
        this.users = users;
        this.passwords = passwords;
        this.schoolId = schoolId;
        this.email = email;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (email.length() > 50 || !email.matches("[^\\s@]+@[^\\s@]+") || password.isBlank()
                || password.length() < 12 || password.length() > 128) {
            throw new IllegalArgumentException("Invalid bootstrap email or password length");
        }

        schools.lock(schoolId);
        if (users.existsBySchoolIdAndRoleAndPasswordHashIsNotNull(schoolId, UserRole.ADMIN)) {
            throw new IllegalStateException("School already has an administrator with credentials");
        }
        User admin = users.findByEmail(email).orElseGet(User::new);
        if (admin.getId() != null && (!schoolId.equals(admin.getSchoolId()) || admin.getRole() != UserRole.ADMIN)) {
            throw new IllegalStateException("Bootstrap email is already in use");
        }
        if (admin.getId() == null) {
            admin.setFirstName("Admin");
            admin.setLastName("School");
            admin.setSchoolId(schoolId);
            admin.setRole(UserRole.ADMIN);
            admin.setEmail(email);
        }
        admin.setPasswordHash(passwords.encode(password));
        admin.setAuthVersion(UUID.randomUUID());
        users.save(admin);
    }
}
