package com.example.demo;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.Map;
import java.util.UUID;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

final class HttpAccounts {
    static final String PASSWORD = "test account password";

    private final MockMvc mvc;
    private final ObjectMapper json;
    private final JdbcTemplate db;
    private final PasswordEncoder passwords;

    HttpAccounts(MockMvc mvc, ObjectMapper json, JdbcTemplate db, PasswordEncoder passwords) {
        this.mvc = mvc;
        this.json = json;
        this.db = db;
        this.passwords = passwords;
    }

    void clear() {
        db.batchUpdate("DELETE FROM grade", "DELETE FROM subject_students", "DELETE FROM subject",
                "DELETE FROM app_user", "DELETE FROM school");
    }

    UUID school(String name) {
        UUID id = UUID.randomUUID();
        db.update("""
                INSERT INTO school (id, name, address, date_of_construction, type)
                VALUES (?, ?, 'School Street 1', '2000-09-01', 'PRIMARY')
                """, id, name);
        return id;
    }

    UUID user(UUID school, String email, String role) {
        UUID id = UUID.randomUUID();
        db.update("""
                INSERT INTO app_user (id, first_name, last_name, date_of_birth, email, role,
                                      school_id, password_hash, auth_version)
                VALUES (?, 'Jan', 'Kowalski', '2000-01-01', ?, ?, ?, ?, ?)
                """, id, email, role, school, passwords.encode(PASSWORD), UUID.randomUUID());
        return id;
    }

    JsonNode login(String email) throws Exception {
        byte[] response = mvc.perform(post("/api/auth/login").contentType(APPLICATION_JSON)
                        .content(json.writeValueAsBytes(Map.of("email", email, "password", PASSWORD))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        return json.readTree(response);
    }
}
