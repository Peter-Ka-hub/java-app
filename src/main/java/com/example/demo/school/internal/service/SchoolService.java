package com.example.demo.school.internal.service;

import com.example.demo.school.SchoolApi;
import com.example.demo.school.internal.persistence.School;
import com.example.demo.school.internal.persistence.SchoolRepository;
import com.example.demo.shared.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SchoolService implements SchoolApi {
    private final SchoolRepository schools;

    @Override
    public boolean exists(UUID schoolId) {
        return schools.existsById(schoolId);
    }

    public Page<SchoolData> findAll(Pageable pageable) {
        return schools.findAll(pageable).map(SchoolService::toData);
    }

    public SchoolData get(UUID id) {
        return toData(findOrThrow(id));
    }

    @Transactional
    public SchoolData create(SchoolData data) {
        School school = new School();
        apply(school, data);
        return toData(schools.save(school));
    }

    @Transactional
    public SchoolData update(UUID id, SchoolData data) {
        School school = findOrThrow(id);
        apply(school, data);
        return toData(school);
    }

    @Transactional
    public void delete(UUID id) {
        schools.delete(findOrThrow(id));
    }

    private School findOrThrow(UUID id) {
        return schools.findById(id).orElseThrow(() -> new NotFoundException("School not found: " + id));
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
