package com.example.demo;

import liquibase.exception.LiquibaseException;
import liquibase.integration.spring.SpringLiquibase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Import(PostgresTestConfiguration.class)
class DemoApplicationTests {

    @Autowired JdbcTemplate db;
    @Autowired SpringLiquibase liquibase;

    @Test
    void appliesLiquibaseSchemaOnceOnPostgreSql() throws LiquibaseException {
        assertThat(db.queryForObject("SELECT version()", String.class)).startsWith("PostgreSQL");

        List<String> appliedChanges = appliedChanges();
        assertThat(appliedChanges).containsSubsequence(
                "001-create-school-table",
                "002-create-app-user-table",
                "003-create-subject-table",
                "004-create-grade-table",
                "005-create-subject-students-table");

        liquibase.afterPropertiesSet();

        assertThat(appliedChanges()).containsExactlyElementsOf(appliedChanges);
    }

    private List<String> appliedChanges() {
        return db.queryForList("SELECT id FROM databasechangelog ORDER BY orderexecuted", String.class);
    }
}
