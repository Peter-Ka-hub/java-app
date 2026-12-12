package com.example.demo.user.internal.security;

import com.example.demo.shared.Actor;
import com.example.demo.user.internal.persistence.User;
import com.example.demo.user.internal.persistence.UserRepository;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

@Service
public class AuthService {
    private static final Duration ACCESS_TTL = Duration.ofMinutes(10);
    private static final Duration SESSION_TTL = Duration.ofDays(7);
    private static final String VERSION_CLAIM = "auth_version";

    private final UserRepository users;
    private final AuthSessionRepository sessions;
    private final PasswordEncoder passwords;
    private final JwtEncoder jwtEncoder;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();
    private final String dummyHash;

    AuthService(UserRepository users, AuthSessionRepository sessions, PasswordEncoder passwords,
                JwtEncoder jwtEncoder, Clock clock) {
        this.users = users;
        this.sessions = sessions;
        this.passwords = passwords;
        this.jwtEncoder = jwtEncoder;
        this.clock = clock;
        this.dummyHash = passwords.encode(randomToken());
    }

    @Transactional
    public TokenPair login(String email, String password) {
        User user = users.findByEmail(email).filter(AuthService::canAuthenticate).orElse(null);
        String hash = user == null ? dummyHash : user.getPasswordHash();
        if (!passwords.matches(password, hash) || user == null) {
            throw invalidCredentials();
        }

        Instant now = clock.instant();
        UUID sessionId = UUID.randomUUID();
        sessions.deleteExpired(now);
        sessions.create(sessionId, user.getId(), user.getAuthVersion(), now.plus(SESSION_TTL));
        return issue(user, sessionId, now);
    }

    @Transactional(noRollbackFor = BadCredentialsException.class)
    public TokenPair refresh(String token) {
        String hash = digest(token);
        var session = sessions.lockSession(hash).orElseThrow(AuthService::invalidCredentials);
        Instant now = clock.instant();
        if (session.revoked() || !now.isBefore(session.expiresAt())) {
            throw invalidCredentials();
        }
        if (!sessions.useToken(hash, now)) {
            sessions.revoke(session.id(), now);
            throw invalidCredentials();
        }
        User user = users.findById(session.userId())
                .filter(AuthService::canAuthenticate)
                .filter(account -> session.authVersion().equals(account.getAuthVersion()))
                .orElseThrow(AuthService::invalidCredentials);
        return issue(user, session.id(), now);
    }

    @Transactional(readOnly = true)
    Actor verify(Jwt jwt) {
        UUID id;
        try {
            id = UUID.fromString(jwt.getSubject());
        } catch (IllegalArgumentException | NullPointerException ex) {
            throw invalidCredentials();
        }
        User user = users.findById(id)
                .filter(AuthService::canAuthenticate)
                .filter(account -> account.getAuthVersion().toString().equals(jwt.getClaimAsString(VERSION_CLAIM)))
                .orElseThrow(AuthService::invalidCredentials);
        return new Actor(id, user.getSchoolId(), Actor.Role.valueOf(user.getRole().name()));
    }

    private TokenPair issue(User user, UUID sessionId, Instant now) {
        String refreshToken = randomToken();
        sessions.addToken(sessionId, digest(refreshToken));

        var claims = JwtClaimsSet.builder()
                .issuer(AuthConfiguration.ISSUER)
                .audience(List.of(AuthConfiguration.AUDIENCE))
                .subject(user.getId().toString())
                .id(UUID.randomUUID().toString())
                .issuedAt(now)
                .expiresAt(now.plus(ACCESS_TTL))
                .claim(VERSION_CLAIM, user.getAuthVersion().toString())
                .build();
        String accessToken = jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        return new TokenPair(accessToken, refreshToken, ACCESS_TTL.toSeconds());
    }

    private String randomToken() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String digest(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.US_ASCII)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is required", ex);
        }
    }

    private static boolean canAuthenticate(User user) {
        return user.getSchoolId() != null && user.getRole() != null
                && user.getPasswordHash() != null && user.getAuthVersion() != null;
    }

    private static BadCredentialsException invalidCredentials() {
        return new BadCredentialsException("Invalid credentials");
    }

    public record TokenPair(String accessToken, String refreshToken, long expiresIn) {}
}
