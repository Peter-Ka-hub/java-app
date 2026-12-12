package com.example.demo;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.ObjectMapper;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(PostgresTestConfiguration.class)
class SchoolManagementHttpTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate db;
    @Autowired PasswordEncoder passwords;

    private String schoolId;
    private String adminToken;

    @BeforeEach
    void prepareSchool() throws Exception {
        var accounts = new HttpAccounts(mvc, json, db, passwords);
        accounts.clear();
        UUID school = accounts.school("School");
        schoolId = school.toString();
        accounts.user(school, "admin@example.org", "ADMIN");
        adminToken = accounts.login("admin@example.org").get("accessToken").asString();
    }

    @Test
    void servesPingAndRejectsLegacyRoutes() throws Exception {
        mvc.perform(get("/api/ping")).andExpect(status().isOk()).andExpect(content().string("API działa"));
        for (String path : new String[]{"/hello-world", "/user/new"}) {
            perform(get(path)).andExpect(status().isForbidden());
        }
        perform(get("/api/tasks")).andExpect(status().isNotFound());
    }

    @Test
    void readsAndUpdatesSchoolAndManagesItsResources() throws Exception {
        String school = schoolId;
        String teacher = createUser("teacher@example.org", "TEACHER", school);
        String student = createUser("student@example.org", "STUDENT", school);
        String subject = create("/api/subjects", subjectRequest(teacher, quoted(student)));
        String grade = create("/api/grades", gradeRequest("B", "2026-09-10", student, subject));

        perform(get("/api/schools/{id}", school))
                .andExpect(status().isOk()).andExpect(content().json(schoolRequest("School")));
        perform(get("/api/users/{id}", teacher))
                .andExpect(status().isOk()).andExpect(content().json(userRequest("teacher@example.org", "TEACHER", school)))
                .andExpect(jsonPath("$.pesel").doesNotHaveJsonPath());
        perform(get("/api/subjects/{id}", subject))
                .andExpect(status().isOk()).andExpect(content().json(subjectRequest(teacher, quoted(student))));
        perform(get("/api/grades/{id}", grade))
                .andExpect(status().isOk()).andExpect(content().json(gradeRequest("B", "2026-09-10", student, subject)));

        update("/api/schools", school, schoolRequest("Updated School"));
        update("/api/users", teacher, userRequest("new-email@example.org", "TEACHER", null));
        update("/api/subjects", subject, subjectRequest(teacher, quoted(teacher) + ", " + quoted(student)));
        String secondSubject = create("/api/subjects", subjectRequest(teacher, quoted(teacher)));
        String gradeUpdate = gradeRequest("F", "2026-10-12", teacher, secondSubject);
        update("/api/grades", grade, gradeUpdate);

        perform(get("/api/schools/{id}", school)).andExpect(jsonPath("$.name").value("Updated School"));
        perform(get("/api/users/{id}", teacher))
                .andExpect(jsonPath("$.email").value("new-email@example.org"))
                .andExpect(jsonPath("$.schoolId").value(school));
        perform(get("/api/subjects/{id}", subject))
                .andExpect(jsonPath("$.studentIds").value(containsInAnyOrder(teacher, student)));
        perform(get("/api/grades/{id}", grade)).andExpect(content().json(gradeUpdate));

        remove("/api/grades", grade);
        remove("/api/subjects", secondSubject);
        remove("/api/subjects", subject);
        remove("/api/users", student);
        remove("/api/users", teacher);
        assertThat(db.queryForObject("SELECT COUNT(*) FROM subject_students", Integer.class)).isZero();
    }

    @Test
    void paginatesAllCollectionsWithTheSameDefaultsAndLimits() throws Exception {
        String school = schoolId;
        String teacher = createUser("teacher@example.org", "TEACHER", school);
        String subject = create("/api/subjects", subjectRequest(teacher, quoted(teacher)));
        create("/api/grades", gradeRequest("A", "2026-09-10", teacher, subject));
        create("/api/grades", gradeRequest("C", "2026-09-11", teacher, subject));

        for (String path : new String[]{"/api/schools", "/api/users", "/api/subjects", "/api/grades"}) {
            int total = path.equals("/api/grades") || path.equals("/api/users") ? 2 : 1;
            perform(get(path))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(total))
                    .andExpect(jsonPath("$.page").value(0))
                    .andExpect(jsonPath("$.size").value(20))
                    .andExpect(jsonPath("$.totalPages").value(1))
                    .andExpect(jsonPath("$.totalElements").value(total));
            perform(get(path).param("page", "1").param("size", "1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(total - 1))
                    .andExpect(jsonPath("$.page").value(1))
                    .andExpect(jsonPath("$.size").value(1))
                    .andExpect(jsonPath("$.totalPages").value(total))
                    .andExpect(jsonPath("$.totalElements").value(total));
            perform(get(path).param("page", "1").param("size", "100"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.size").value(100))
                    .andExpect(jsonPath("$.items").isEmpty());
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/schools", "/api/users", "/api/subjects", "/api/grades"})
    void rejectsInvalidPaginationParameters(String path) throws Exception {
        expectError(perform(get(path).param("page", "-1")), 400, path)
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.errors.length()").value(1));
        for (String size : new String[]{"0", "101"}) {
            expectError(perform(get(path).param("size", size)), 400, path)
                    .andExpect(jsonPath("$.message").value("Validation failed"))
                    .andExpect(jsonPath("$.errors.length()").value(1));
        }
        expectError(perform(get(path).param("page", "-1").param("size", "101")), 400, path)
                .andExpect(jsonPath("$.errors.length()").value(2));
    }

    @Test
    void reportsInvalidPayloadsAndMissingResourcesInTheErrorFormat() throws Exception {
        for (String path : new String[]{"/api/schools", "/api/users", "/api/subjects", "/api/grades"}) {
            String missing = path + "/" + UUID.randomUUID();
            expectError(perform(get(path + "/invalid-uuid")), 400, path + "/invalid-uuid");
            expectError(perform(get(missing)), 404, missing);
            expectError(perform(delete(missing)), path.endsWith("/schools") ? 403 : 404, missing);
            if (path.endsWith("/schools")) {
                expectError(perform(post(path).contentType(APPLICATION_JSON).content("{}")), 403, path);
            } else {
                expectError(perform(post(path).contentType(APPLICATION_JSON).content("{}")), 400, path)
                        .andExpect(jsonPath("$.message").value("Validation failed"))
                        .andExpect(jsonPath("$.errors").isNotEmpty());
            }
        }
        expectError(perform(post("/api/grades").contentType(APPLICATION_JSON).content(
                gradeRequest("G", "2026-09-10", UUID.randomUUID().toString(), UUID.randomUUID().toString()))),
                400, "/api/grades");
    }

    @Test
    void rejectsUnknownSchoolsAndDuplicateEmailAndRollsBackUserUpdates() throws Exception {
        String school = schoolId;
        String user = createUser("first@example.org", "STUDENT", school);
        createUser("taken@example.org", "STUDENT", school);
        String missingSchool = UUID.randomUUID().toString();
        String path = "/api/users/" + user;

        expectError(perform(post("/api/users").contentType(APPLICATION_JSON)
                        .content(userRequest("second@example.org", "STUDENT", missingSchool))), 404, "/api/users")
                .andExpect(jsonPath("$.message").value("School not found: " + missingSchool));
        expectError(perform(put(path).contentType(APPLICATION_JSON)
                        .content(userRequest("taken@example.org", "ADMIN", null))), 409, path)
                .andExpect(jsonPath("$.message").value("Data integrity violation"));
        perform(get(path)).andExpect(content().json(userRequest("first@example.org", "STUDENT", school)));
    }

    @Test
    void validatesSubjectTeacherAndMembershipAndReplacesTheJoinRows() throws Exception {
        String teacher = createUser("teacher@example.org", "TEACHER", null);
        String first = createUser("first@example.org", "STUDENT", null);
        String second = createUser("second@example.org", "ADMIN", null);
        String missing = UUID.randomUUID().toString();
        String subjects = "/api/subjects";

        expectError(perform(post(subjects).contentType(APPLICATION_JSON)
                        .content(subjectRequest(missing, quoted(missing)))), 404, subjects)
                .andExpect(jsonPath("$.message").value("Teacher not found: " + missing));
        expectError(perform(post(subjects).contentType(APPLICATION_JSON)
                        .content(subjectRequest(first, quoted(missing)))), 400, subjects)
                .andExpect(jsonPath("$.message").value("User " + first + " is not a TEACHER"));
        expectError(perform(post(subjects).contentType(APPLICATION_JSON)
                        .content(subjectRequest(teacher, quoted(missing)))), 404, subjects)
                .andExpect(jsonPath("$.message").value("Some students do not exist"));
        assertThat(db.queryForObject("SELECT COUNT(*) FROM subject", Integer.class)).isZero();

        var response = perform(post(subjects).contentType(APPLICATION_JSON)
                        .content(subjectRequest(teacher, quoted(first) + ", " + quoted(first))))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.studentIds").value(contains(first)))
                .andReturn().getResponse();
        String subject = json.readTree(response.getContentAsByteArray()).get("id").asString();
        String path = subjects + "/" + subject;
        perform(get(path)).andExpect(jsonPath("$.studentIds").value(contains(first)));
        assertThat(db.queryForObject("SELECT students_id FROM subject_students WHERE subject_id = ?",
                UUID.class, UUID.fromString(subject))).isEqualTo(UUID.fromString(first));

        expectError(perform(put(path).contentType(APPLICATION_JSON)
                        .content(subjectRequest(teacher, quoted(missing)))), 404, path);
        perform(get(path)).andExpect(jsonPath("$.studentIds").value(contains(first)));
        update(subjects, subject, subjectRequest(teacher, quoted(second)));
        perform(get(path)).andExpect(jsonPath("$.studentIds").value(contains(second)));
        perform(put(path).contentType(APPLICATION_JSON)
                        .content("""
                                {"name": "Math", "teacherId": "%s"}
                                """.formatted(teacher)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.studentIds").isEmpty());
        assertThat(db.queryForObject("SELECT COUNT(*) FROM subject_students", Integer.class)).isZero();
    }

    @Test
    void preservesGradeValidationOrderAndKeepsExistingGradeOnRejectedUpdate() throws Exception {
        String teacher = createUser("teacher@example.org", "TEACHER", null);
        String student = createUser("student@example.org", "STUDENT", null);
        String subject = create("/api/subjects", subjectRequest(teacher, quoted(student)));
        String missing = UUID.randomUUID().toString();
        String grades = "/api/grades";
        String scoreDate = "2026-09-10";
        String original = gradeRequest("C", scoreDate, student, subject);
        String grade = create(grades, original);

        expectError(perform(post(grades).contentType(APPLICATION_JSON)
                        .content(gradeRequest("A", scoreDate, missing, missing))), 404, grades)
                .andExpect(jsonPath("$.message").value("Student not found: " + missing));
        expectError(perform(post(grades).contentType(APPLICATION_JSON)
                        .content(gradeRequest("A", scoreDate, student, missing))), 404, grades)
                .andExpect(jsonPath("$.message").value("Subject not found: " + missing));
        expectError(perform(put(grades + "/" + missing).contentType(APPLICATION_JSON)
                        .content(gradeRequest("A", scoreDate, missing, missing))), 404, grades + "/" + missing)
                .andExpect(jsonPath("$.message").value("Grade not found: " + missing));
        String gradePath = grades + "/" + grade;
        expectError(perform(put(gradePath).contentType(APPLICATION_JSON)
                        .content(gradeRequest("A", scoreDate, teacher, subject))), 400, gradePath)
                .andExpect(jsonPath("$.message").value("Student is not enrolled in subject " + subject));
        perform(get(gradePath)).andExpect(content().json(original));
        assertThat(db.queryForObject("SELECT COUNT(*) FROM grade", Integer.class)).isEqualTo(1);
    }

    @Test
    void foreignKeysPreventDeletesAndFailedSubjectDeleteKeepsMembership() throws Exception {
        String school = schoolId;
        String teacher = createUser("teacher@example.org", "TEACHER", school);
        String student = createUser("student@example.org", "STUDENT", school);
        String subject = create("/api/subjects", subjectRequest(teacher, quoted(student)));
        String grade = create("/api/grades", gradeRequest("A", "2026-09-10", student, subject));

        for (String path : new String[]{"/api/users/" + teacher, "/api/users/" + student, "/api/subjects/" + subject}) {
            expectError(perform(delete(path)), 409, path)
                    .andExpect(jsonPath("$.message").value("Data integrity violation"));
        }
        perform(get("/api/subjects/{id}", subject))
                .andExpect(jsonPath("$.studentIds").value(contains(student)));
        perform(get("/api/grades/{id}", grade)).andExpect(status().isOk());

        remove("/api/grades", grade);
        remove("/api/subjects", subject);
        remove("/api/users", teacher);
        remove("/api/users", student);
    }

    @Test
    void hidesUnscopedLegacyRowsAndPreservesUnexposedUserData() throws Exception {
        UUID grade = UUID.randomUUID();
        UUID subject = UUID.randomUUID();
        db.update("INSERT INTO grade (id) VALUES (?)", grade);
        db.update("INSERT INTO subject (id) VALUES (?)", subject);
        String user = createUser("first@example.org", "STUDENT", null);
        db.update("UPDATE app_user SET pesel = ? WHERE id = ?", "00000000000", UUID.fromString(user));

        perform(get("/api/grades/{id}", grade)).andExpect(status().isNotFound());
        perform(get("/api/subjects/{id}", subject)).andExpect(status().isNotFound());
        update("/api/users", user, userRequest("updated@example.org", "STUDENT", null));
        assertThat(db.queryForObject("SELECT pesel FROM app_user WHERE id = ?", String.class, UUID.fromString(user)))
                .isEqualTo("00000000000");
    }

    private ResultActions perform(MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request.header("Authorization", "Bearer " + adminToken));
    }

    private String createUser(String email, String role, String schoolId) throws Exception {
        return create("/api/users", userRequest(email, role, schoolId));
    }

    private String create(String path, String body) throws Exception {
        var response = perform(post(path).contentType(APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andExpect(content().json(body))
                .andReturn().getResponse();
        return UUID.fromString(json.readTree(response.getContentAsByteArray()).get("id").asString()).toString();
    }

    private void update(String path, String id, String body) throws Exception {
        perform(put(path + "/" + id).contentType(APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id))
                .andExpect(content().json(body));
    }

    private void remove(String path, String id) throws Exception {
        perform(delete(path + "/" + id)).andExpect(status().isNoContent());
        expectError(perform(get(path + "/" + id)), 404, path + "/" + id);
    }

    private ResultActions expectError(ResultActions result, int statusCode, String path) throws Exception {
        return result.andExpect(status().is(statusCode))
                .andExpect(jsonPath("$.status").value(statusCode)).andExpect(jsonPath("$.path").value(path))
                .andExpect(jsonPath("$.timestamp").isString()).andExpect(jsonPath("$.error").isString())
                .andExpect(jsonPath("$.message").isString()).andExpect(jsonPath("$.errors").isArray());
    }

    private static String schoolRequest(String name) {
        return """
                {"name": "%s", "type": "PRIMARY", "dateOfConstruction": "2000-09-01", "address": "School Street 1"}
                """.formatted(name);
    }

    private static String userRequest(String email, String role, String schoolId) {
        return """
                {"firstName": "Jan", "lastName": "Kowalski", "email": "%s", "role": "%s",
                 "dateOfBirth": "2000-01-01"%s}
                """.formatted(email, role, schoolId == null ? "" : ", \"schoolId\": " + quoted(schoolId));
    }

    private static String subjectRequest(String teacherId, String students) {
        return """
                {"name": "Math", "teacherId": "%s", "studentIds": [%s]}
                """.formatted(teacherId, students);
    }

    private static String gradeRequest(String score, String date, String studentId, String subjectId) {
        return """
                {"score": "%s", "dateOfScore": "%s", "studentId": "%s", "subjectId": "%s"}
                """.formatted(score, date, studentId, subjectId);
    }

    private static String quoted(String value) {
        return "\"" + value + "\"";
    }
}
