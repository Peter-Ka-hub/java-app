package com.example.demo.user;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface UserApi {
    boolean exists(UUID userId);

    Optional<UserSummary> findById(UUID userId);

    boolean allExist(Set<UUID> userIds);
}
