package com.example.demo.school.internal.service;

import com.example.demo.school.SchoolApi;
import com.example.demo.school.internal.persistence.School;
import com.example.demo.school.internal.persistence.SchoolRepository;
import com.example.demo.shared.Actor;
import com.example.demo.shared.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SchoolService implements SchoolApi {
    private final SchoolRepository schools;

    @Override
    @Transactional
    public void lock(UUID schoolId) {
        schools.findForUpdate(schoolId).orElseThrow(() -> notFound(schoolId));
    }

    public Page<SchoolData> findAll(Actor actor, Pageable pageable) {
        SchoolData school = get(actor, actor.schoolId());
        return new PageImpl<>(pageable.getOffset() == 0 ? List.of(school) : List.of(), pageable, 1);
    }

    public SchoolData get(Actor actor, UUID id) {
        requireOwnSchool(actor, id);
        return schools.findById(id).map(SchoolService::toData).orElseThrow(() -> notFound(id));
    }

    @Transactional
    public SchoolData update(Actor actor, UUID id, SchoolData data) {
        requireOwnSchool(actor, id);
        School school = schools.findForUpdate(id).orElseThrow(() -> notFound(id));
        apply(school, data);
        return toData(school);
    }

    private static void requireOwnSchool(Actor actor, UUID id) {
        if (!actor.schoolId().equals(id)) {
            throw notFound(id);
        }
    }

    private static NotFoundException notFound(UUID id) {
        return new NotFoundException("School not found: " + id);
    }

    private static void apply(School school, SchoolData data) {
        school.setName(data.name());
        school.setDateOfConstruction(data.dateOfConstruction());
        school.setType(data.type());
        school.setAddress(data.address());
    }

    private static SchoolData toData(School school) {
        return new SchoolData(school.getId(), school.getName(), school.getDateOfConstruction(),
                school.getType(), school.getAddress());
    }
}
