package com.example.demo.subject.internal.adapter.out.persistence;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "subject")
@Getter
@Setter
class SubjectJpaEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private String name;

    @Column(name = "teacher_id")
    private UUID teacherId;

    @ElementCollection
    @CollectionTable(name = "subject_students", joinColumns = @JoinColumn(name = "subject_id"))
    @Column(name = "students_id", nullable = false)
    private Set<UUID> studentIds = new HashSet<>();

    protected SubjectJpaEntity() {
    }
}
