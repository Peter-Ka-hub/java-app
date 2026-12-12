package com.example.demo.user;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface UserApi {
    boolean exists(UUID userId, UUID schoolId);

    Optional<UserSummary> findById(UUID userId, UUID schoolId);

    boolean allExist(Set<UUID> userIds, UUID schoolId);
}
