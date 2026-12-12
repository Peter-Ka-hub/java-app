package com.example.demo.grade.internal.adapter.out.persistence;

import com.example.demo.PostgresTestConfiguration;
import com.example.demo.grade.internal.application.port.out.GradeRepository;
import com.example.demo.grade.internal.domain.Grade;
import com.example.demo.grade.internal.domain.Score;
import com.example.demo.shared.Actor;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Import(PostgresTestConfiguration.class)
@Transactional
class GradePersistenceAdapterTest {
    @Autowired GradeRepository grades;
    @Autowired EntityManager entityManager;
    @Autowired JdbcTemplate db;

    @Test
    void generatesIdAndPersistsScoresDatesAndForeignKeysAcrossUpdates() {
        UUID school = UUID.randomUUID();
        db.update("INSERT INTO school (id, name) VALUES (?, 'School')", school);
        UUID teacher = insertUser("teacher@example.org", school);
        var actor = new Actor(teacher, school, Actor.Role.ADMIN);
        UUID student = insertUser("first@example.org", school);
        UUID subject = insertSubject(teacher);
        LocalDate date = LocalDate.of(2026, 9, 10);
        Grade stored = grades.save(Grade.forScoring(null, Score.A, date, student, subject));
        assertThat(stored.id()).isNotNull();
        flushAndClear();

        assertThat(grades.findById(actor, stored.id())).contains(stored);
        assertThat(grades.findAll(actor, PageRequest.of(0, 20))).containsExactly(stored);

        Grade updated = Grade.forScoring(stored.id(), Score.F, date.plusDays(2),
                insertUser("second@example.org", school), insertSubject(teacher));
        assertThat(grades.save(updated)).isEqualTo(updated);
        flushAndClear();

        assertThat(db.queryForObject("SELECT score FROM grade WHERE id = ?", String.class, stored.id()))
                .isEqualTo("F");
        assertThat(grades.findById(actor, stored.id())).contains(updated);
        assertThat(grades.findAll(actor, PageRequest.of(0, 20)).getTotalElements()).isEqualTo(1);

        grades.deleteById(stored.id());
        flushAndClear();
        assertThat(grades.findById(actor, stored.id())).isEmpty();
    }

    private UUID insertUser(String email, UUID school) {
        UUID id = UUID.randomUUID();
        db.update("INSERT INTO app_user (id, first_name, email, school_id) VALUES (?, ?, ?, ?)", id, "Jan", email, school);
        return id;
    }

    private UUID insertSubject(UUID teacher) {
        UUID id = UUID.randomUUID();
        db.update("INSERT INTO subject (id, teacher_id) VALUES (?, ?)", id, teacher);
        return id;
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
