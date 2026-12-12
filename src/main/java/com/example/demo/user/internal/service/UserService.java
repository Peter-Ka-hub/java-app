package com.example.demo.user.internal.service;

import com.example.demo.school.SchoolApi;
import com.example.demo.shared.Actor;
import com.example.demo.shared.NotFoundException;
import com.example.demo.user.UserApi;
import com.example.demo.user.UserSummary;
import com.example.demo.user.internal.persistence.User;
import com.example.demo.user.internal.persistence.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService implements UserApi {
    private final UserRepository users;
    private final SchoolApi schools;
    private final PasswordEncoder passwords;

    @Override
    public boolean exists(UUID userId, UUID schoolId) {
        return users.existsByIdAndSchoolId(userId, schoolId);
    }

    @Override
    public Optional<UserSummary> findById(UUID userId, UUID schoolId) {
        return users.findByIdAndSchoolId(userId, schoolId).map(user -> new UserSummary(user.getRole()));
    }

    @Override
    public boolean allExist(Set<UUID> userIds, UUID schoolId) {
        return userIds.isEmpty() || users.countByIdInAndSchoolId(userIds, schoolId) == userIds.size();
    }

    public Page<UserData> findAll(Actor actor, Pageable pageable) {
        return users.findVisible(actor.schoolId(), actor.id(), actor.role().name(), pageable).map(UserService::toData);
    }

    public UserData get(Actor actor, UUID id) {
        return users.findVisible(actor.schoolId(), actor.id(), actor.role().name(), id)
                .map(UserService::toData)
                .orElseThrow(() -> new NotFoundException("User not found: " + id));
    }

    @Transactional
    public UserData create(Actor actor, UserData data, String password) {
        schools.lock(actor.schoolId());
        var user = new User();
        user.setSchoolId(actor.schoolId());
        apply(user, data, password);
        return toData(users.save(user));
    }

    @Transactional
    public UserData update(Actor actor, UUID id, UserData data, String password) {
        schools.lock(actor.schoolId());
        User user = findOrThrow(actor, id);
        apply(user, data, password);
        return toData(user);
    }

    @Transactional
    public void delete(Actor actor, UUID id) {
        schools.lock(actor.schoolId());
        users.delete(findOrThrow(actor, id));
    }

    private User findOrThrow(Actor actor, UUID id) {
        return users.findByIdAndSchoolId(id, actor.schoolId())
                .orElseThrow(() -> new NotFoundException("User not found: " + id));
    }

    private void apply(User user, UserData data, String password) {
        if (data.schoolId() != null && !data.schoolId().equals(user.getSchoolId())) {
            throw new NotFoundException("School not found: " + data.schoolId());
        }
        if (password != null) {
            user.setPasswordHash(passwords.encode(password));
        }
        if (password != null || !Objects.equals(user.getEmail(), data.email()) || user.getRole() != data.role()) {
            user.setAuthVersion(UUID.randomUUID());
        }

        user.setFirstName(data.firstName());
        user.setLastName(data.lastName());
        user.setRole(data.role());
        user.setDateOfBirth(data.dateOfBirth());
        user.setEmail(data.email());
    }

    private static UserData toData(User user) {
        return new UserData(user.getId(), user.getFirstName(), user.getLastName(), user.getRole(),
                user.getDateOfBirth(), user.getEmail(), user.getSchoolId());
    }
}
