package com.example.demo.user.internal.security;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

@Repository
class AuthSessionRepository {
    private final JdbcClient db;

    AuthSessionRepository(JdbcClient db) {
        this.db = db;
    }

    void deleteExpired(Instant now) {
        db.sql("DELETE FROM auth_session WHERE expires_at <= :now")
                .param("now", atUtc(now))
                .update();
    }

    void create(UUID id, UUID userId, UUID version, Instant expiresAt) {
        db.sql("""
                INSERT INTO auth_session (id, user_id, auth_version, expires_at)
                VALUES (:id, :user, :version, :expiry)
                """)
                .param("id", id)
                .param("user", userId)
                .param("version", version)
                .param("expiry", atUtc(expiresAt))
                .update();
    }

    void addToken(UUID sessionId, String hash) {
        db.sql("INSERT INTO auth_refresh_token (session_id, token_hash) VALUES (:id, :hash)")
                .param("id", sessionId)
                .param("hash", hash)
                .update();
    }

    Optional<Session> lockSession(String tokenHash) {
        return db.sql("""
                SELECT s.id, s.user_id, s.auth_version, s.expires_at, s.revoked_at
                FROM auth_session s JOIN auth_refresh_token t ON t.session_id = s.id
                WHERE t.token_hash = :hash
                FOR UPDATE OF s
                """)
                .param("hash", tokenHash)
                .query((row, number) -> new Session(row.getObject("id", UUID.class),
                        row.getObject("user_id", UUID.class), row.getObject("auth_version", UUID.class),
                        row.getObject("expires_at", OffsetDateTime.class).toInstant(),
                        row.getObject("revoked_at", OffsetDateTime.class) != null))
                .optional();
    }

    boolean useToken(String hash, Instant now) {
        return db.sql("UPDATE auth_refresh_token SET used_at = :now WHERE token_hash = :hash AND used_at IS NULL")
                .param("now", atUtc(now))
                .param("hash", hash)
                .update() == 1;
    }

    void revoke(UUID sessionId, Instant now) {
        db.sql("UPDATE auth_session SET revoked_at = :now WHERE id = :id")
                .param("now", atUtc(now))
                .param("id", sessionId)
                .update();
    }

    private static OffsetDateTime atUtc(Instant instant) {
        return instant.atOffset(ZoneOffset.UTC);
    }

    record Session(UUID id, UUID userId, UUID authVersion, Instant expiresAt, boolean revoked) {}
}
