package com.example.demo.grade.internal.adapter.out.persistence;

import com.example.demo.grade.internal.application.port.out.GradeRepository;
import com.example.demo.grade.internal.domain.Grade;
import com.example.demo.grade.internal.domain.Score;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:grade-persistence")
@Transactional
class GradePersistenceAdapterTest {
    @Autowired GradeRepository grades;
    @Autowired EntityManager entityManager;
    @Autowired JdbcTemplate db;

    @Test
    void generatesIdAndPersistsScoresDatesAndForeignKeysAcrossUpdates() {
        UUID student = insertUser("first@example.org");
        UUID subject = insertSubject();
        LocalDate date = LocalDate.of(2026, 9, 10);
        Grade stored = grades.save(Grade.forScoring(null, Score.A, date, student, subject));
        assertThat(stored.id()).isNotNull();
        flushAndClear();

        assertThat(grades.findById(stored.id())).contains(stored);
        assertThat(grades.findAll(PageRequest.of(0, 20))).containsExactly(stored);

        Grade updated = Grade.forScoring(stored.id(), Score.F, date.plusDays(2),
                insertUser("second@example.org"), insertSubject());
        assertThat(grades.save(updated)).isEqualTo(updated);
        flushAndClear();

        assertThat(db.queryForObject("SELECT score FROM grade WHERE id = ?", String.class, stored.id()))
                .isEqualTo("F");
        assertThat(grades.findById(stored.id())).contains(updated);
        assertThat(grades.findAll(PageRequest.of(0, 20)).getTotalElements()).isEqualTo(1);

        grades.deleteById(stored.id());
        flushAndClear();
        assertThat(grades.findById(stored.id())).isEmpty();
    }

    private UUID insertUser(String email) {
        UUID id = UUID.randomUUID();
        db.update("INSERT INTO app_user (id, first_name, email) VALUES (?, ?, ?)", id, "Jan", email);
        return id;
    }

    private UUID insertSubject() {
        UUID id = UUID.randomUUID();
        db.update("INSERT INTO subject (id) VALUES (?)", id);
        return id;
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
