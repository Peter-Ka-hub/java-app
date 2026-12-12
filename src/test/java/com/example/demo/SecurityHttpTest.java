package com.example.demo;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(PostgresTestConfiguration.class)
class SecurityHttpTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate db;
    @Autowired PasswordEncoder passwords;
    @Autowired JwtEncoder encoder;
    @Autowired JwtDecoder decoder;

    private HttpAccounts accounts;

    @BeforeEach
    void clearDatabase() {
        accounts = new HttpAccounts(mvc, json, db, passwords);
        accounts.clear();
    }

    @Test
    void rejectsMissingTamperedAndExpiredCredentialsAndHidesLoginFailures() throws Exception {
        UUID school = accounts.school("School");
        UUID admin = accounts.user(school, "admin@example.org", "ADMIN");
        accounts.user(null, "unassigned@example.org", "ADMIN");
        db.update("""
                INSERT INTO app_user (id, first_name, email, role, school_id)
                VALUES (?, 'Legacy', 'legacy@example.org', 'ADMIN', ?)
                """, UUID.randomUUID(), school);

        mvc.perform(get("/api/users"))
                .andExpect(status().isUnauthorized()).andExpect(header().string("WWW-Authenticate", "Bearer"))
                .andExpect(jsonPath("$.path").value("/api/users"));
        for (String email : new String[]{"absent@example.org", "unassigned@example.org", "legacy@example.org"}) {
            mvc.perform(post("/api/auth/login").contentType(APPLICATION_JSON).content(json.writeValueAsBytes(
                            Map.of("email", email, "password", HttpAccounts.PASSWORD))))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.message").value("Missing or invalid credentials"));
        }
        mvc.perform(post("/api/auth/login").contentType(APPLICATION_JSON)
                        .content("{\"email\":\"admin@example.org\",\"password\":\"wrong password\"}"))
                .andExpect(status().isUnauthorized());

        String token = login("admin@example.org");
        assertThat(decoder.decode(token).getSubject()).isEqualTo(admin.toString());
        String tampered = token.substring(0, token.lastIndexOf('.') + 1) + "invalid";
        perform(get("/api/users"), tampered).andExpect(status().isUnauthorized());

        Instant now = Instant.now();
        var original = decoder.decode(token);
        var expiredClaims = JwtClaimsSet.builder().issuer(original.getClaimAsString("iss"))
                .audience(List.of("urn:java-app:api")).subject(original.getSubject())
                .issuedAt(now.minusSeconds(900)).expiresAt(now.minusSeconds(120))
                .claim("auth_version", original.getClaimAsString("auth_version")).build();
        var expired = encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), expiredClaims));
        perform(get("/api/users"), expired.getTokenValue()).andExpect(status().isUnauthorized());
    }

    @Test
    void rotatesRefreshTokensAndRevokesTheirSessionOnReplay() throws Exception {
        accounts.user(accounts.school("School"), "student@example.org", "STUDENT");
        var tokens = accounts.login("student@example.org");
        String initial = tokens.get("refreshToken").asString();
        assertThat(db.queryForObject("SELECT count(*) FROM auth_refresh_token WHERE token_hash = ?", Long.class, initial))
                .isZero();
        perform(get("/api/users"), initial).andExpect(status().isUnauthorized());
        refresh(tokens.get("accessToken").asString()).andExpect(status().isBadRequest());

        var newTokens = json.readTree(refresh(initial).andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andReturn().getResponse().getContentAsByteArray());
        String next = newTokens.get("refreshToken").asString();
        assertThat(next).isNotEqualTo(initial);
        perform(get("/api/users"), newTokens.get("accessToken").asString()).andExpect(status().isOk());

        refresh(initial).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.status").value(401));
        refresh(next).andExpect(status().isUnauthorized());
    }

    @Test
    void hashesNewCredentialsAndInvalidatesTokensOnPasswordChange() throws Exception {
        UUID school = accounts.school("School");
        accounts.user(school, "admin@example.org", "ADMIN");
        String admin = login("admin@example.org");
        String user = """
                {"firstName":"Jan","lastName":"Kowalski","dateOfBirth":"2000-01-01",
                 "email":"student@example.org","role":"STUDENT","password":"test account password"}
                """;
        byte[] response = perform(post("/api/users").contentType(APPLICATION_JSON).content(user), admin)
                .andExpect(status().isCreated()).andExpect(jsonPath("$.password").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.passwordHash").doesNotHaveJsonPath())
                .andReturn().getResponse().getContentAsByteArray();
        String id = json.readTree(response).get("id").asString();
        String hash = db.queryForObject("SELECT password_hash FROM app_user WHERE id = ?", String.class, UUID.fromString(id));
        assertThat(hash).startsWith("$argon2id$").isNotEqualTo(HttpAccounts.PASSWORD);
        assertThat(passwords.matches(HttpAccounts.PASSWORD, hash)).isTrue();
        var tokens = accounts.login("student@example.org");

        perform(put("/api/users/" + id).contentType(APPLICATION_JSON)
                        .content(user.replace(HttpAccounts.PASSWORD, "new secure test password")), admin)
                .andExpect(status().isOk());
        perform(get("/api/users/" + id), tokens.get("accessToken").asString()).andExpect(status().isUnauthorized());
        refresh(tokens.get("refreshToken").asString()).andExpect(status().isUnauthorized());
    }

    @Test
    void enforcesTenantAndRoleScopeForListsDetailsWritesAndActuator() throws Exception {
        UUID a = accounts.school("A");
        UUID b = accounts.school("B");
        accounts.user(a, "admin@example.org", "ADMIN");
        UUID teacher = accounts.user(a, "teacher@example.org", "TEACHER");
        UUID student = accounts.user(a, "student@example.org", "STUDENT");
        UUID classmate = accounts.user(a, "classmate@example.org", "STUDENT");
        UUID outsider = accounts.user(a, "outsider@example.org", "STUDENT");
        UUID otherTeacher = accounts.user(b, "teacher-b@example.org", "TEACHER");
        UUID otherStudent = accounts.user(b, "student-b@example.org", "STUDENT");
        UUID subject = subject(teacher, student, classmate);
        UUID foreignSubject = subject(otherTeacher, otherStudent);
        UUID mixedSubject = subject(teacher, otherStudent);
        UUID grade = grade(student, subject);
        UUID classmateGrade = grade(classmate, subject);
        UUID foreignGrade = grade(otherStudent, foreignSubject);
        UUID mixedGrade = grade(otherStudent, subject);

        String admin = login("admin@example.org");
        String teacherToken = login("teacher@example.org");
        String studentToken = login("student@example.org");

        perform(get("/api/schools"), admin).andExpect(jsonPath("$.totalElements").value(1));
        perform(get("/api/users").param("size", "1"), admin).andExpect(jsonPath("$.totalElements").value(5));
        perform(get("/api/subjects"), admin).andExpect(jsonPath("$.totalElements").value(1));
        perform(get("/api/grades").param("size", "1"), admin).andExpect(jsonPath("$.totalElements").value(2));
        for (String path : new String[]{"/api/schools/" + b, "/api/users/" + otherStudent,
                "/api/subjects/" + foreignSubject, "/api/subjects/" + mixedSubject,
                "/api/grades/" + foreignGrade, "/api/grades/" + mixedGrade}) {
            perform(get(path), admin).andExpect(status().isNotFound());
        }
        perform(post("/api/subjects").contentType(APPLICATION_JSON)
                        .content("{\"name\":\"Math\",\"teacherId\":\"%s\",\"studentIds\":[\"%s\"]}"
                                .formatted(teacher, otherStudent)), admin)
                .andExpect(status().isNotFound());
        perform(put("/api/grades/" + grade).contentType(APPLICATION_JSON)
                        .content(gradeRequest(otherStudent, foreignSubject)), teacherToken)
                .andExpect(status().isNotFound());
        perform(delete("/api/users/" + otherStudent), admin).andExpect(status().isNotFound());

        perform(get("/api/users"), teacherToken).andExpect(jsonPath("$.totalElements").value(3));
        perform(get("/api/users/" + outsider), teacherToken).andExpect(status().isNotFound());
        perform(post("/api/users").contentType(APPLICATION_JSON).content("{}"), teacherToken)
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.status").value(403));
        perform(post("/api/grades").contentType(APPLICATION_JSON).content(gradeRequest(outsider, subject)), teacherToken)
                .andExpect(status().isBadRequest());
        perform(post("/api/grades").contentType(APPLICATION_JSON).content(gradeRequest(student, subject)), teacherToken)
                .andExpect(status().isCreated());

        perform(get("/api/subjects/" + subject), studentToken)
                .andExpect(jsonPath("$.studentIds.length()").value(1))
                .andExpect(jsonPath("$.studentIds[0]").value(student.toString()));
        perform(get("/api/grades/" + classmateGrade), studentToken).andExpect(status().isNotFound());
        perform(delete("/api/grades/" + grade), studentToken).andExpect(status().isForbidden());

        mvc.perform(get("/actuator/health")).andExpect(status().isUnauthorized());
        perform(get("/actuator/health"), teacherToken).andExpect(status().isForbidden());
        perform(get("/actuator/health"), admin).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP")).andExpect(jsonPath("$.components").doesNotHaveJsonPath());
        perform(get("/actuator/env"), admin).andExpect(status().isForbidden());
    }

    private UUID subject(UUID teacher, UUID... students) {
        UUID id = UUID.randomUUID();
        db.update("INSERT INTO subject (id, name, teacher_id) VALUES (?, 'Subject', ?)", id, teacher);
        for (UUID student : students) {
            db.update("INSERT INTO subject_students (subject_id, students_id) VALUES (?, ?)", id, student);
        }
        return id;
    }

    private UUID grade(UUID student, UUID subject) {
        UUID id = UUID.randomUUID();
        db.update("INSERT INTO grade (id, score, date_of_score, student_id, subject_id) VALUES (?, 'A', '2026-09-10', ?, ?)",
                id, student, subject);
        return id;
    }

    private static String gradeRequest(UUID student, UUID subject) {
        return """
                {"score":"A","dateOfScore":"2026-09-10","studentId":"%s","subjectId":"%s"}
                """.formatted(student, subject);
    }

    private String login(String email) throws Exception {
        return accounts.login(email).get("accessToken").asString();
    }

    private ResultActions refresh(String token) throws Exception {
        return mvc.perform(post("/api/auth/refresh").contentType(APPLICATION_JSON)
                .content(json.writeValueAsBytes(Map.of("refreshToken", token))));
    }

    private ResultActions perform(MockHttpServletRequestBuilder request, String token) throws Exception {
        return mvc.perform(request.header("Authorization", "Bearer " + token));
    }
}
