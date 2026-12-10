package com.example.demo.user.internal.service;

import com.example.demo.school.SchoolApi;
import com.example.demo.shared.NotFoundException;
import com.example.demo.user.UserApi;
import com.example.demo.user.UserSummary;
import com.example.demo.user.internal.persistence.User;
import com.example.demo.user.internal.persistence.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService implements UserApi {
    private final UserRepository users;
    private final SchoolApi schools;

    @Override
    public boolean exists(UUID userId) {
        return users.existsById(userId);
    }

    @Override
    public Optional<UserSummary> findById(UUID userId) {
        return users.findById(userId).map(user -> new UserSummary(user.getRole()));
    }

    @Override
    public boolean allExist(Set<UUID> userIds) {
        return users.findAllById(userIds).size() == userIds.size();
    }

    public Page<UserData> findAll(Pageable pageable) {
        return users.findAll(pageable).map(UserService::toData);
    }

    public UserData get(UUID id) {
        return toData(findOrThrow(id));
    }

    @Transactional
    public UserData create(UserData data) {
        User user = new User();
        apply(user, data);
        return toData(users.save(user));
    }

    @Transactional
    public UserData update(UUID id, UserData data) {
        User user = findOrThrow(id);
        apply(user, data);
        return toData(user);
    }

    @Transactional
    public void delete(UUID id) {
        users.delete(findOrThrow(id));
    }

    private User findOrThrow(UUID id) {
        return users.findById(id).orElseThrow(() -> new NotFoundException("User not found: " + id));
    }

    private void apply(User user, UserData data) {
        UUID schoolId = data.schoolId();
        if (schoolId != null && !schools.exists(schoolId)) {
            throw new NotFoundException("School not found: " + schoolId);
        }

        user.setFirstName(data.firstName());
        user.setLastName(data.lastName());
        user.setRole(data.role());
        user.setDateOfBirth(data.dateOfBirth());
        user.setEmail(data.email());
        user.setSchoolId(schoolId);
    }

    private static UserData toData(User user) {
        return new UserData(user.getId(), user.getFirstName(), user.getLastName(), user.getRole(),
                user.getDateOfBirth(), user.getEmail(), user.getSchoolId());
    }
}
