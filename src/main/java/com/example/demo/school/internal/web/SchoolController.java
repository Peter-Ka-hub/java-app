package com.example.demo.school.internal.web;

import com.example.demo.api.generated.api.SchoolsApi;
import com.example.demo.api.generated.model.SchoolPageResponse;
import com.example.demo.api.generated.model.SchoolRequest;
import com.example.demo.api.generated.model.SchoolResponse;
import com.example.demo.school.internal.service.SchoolService;
import com.example.demo.school.internal.service.SchoolData;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class SchoolController implements SchoolsApi {
    private final SchoolService service;
    private final SchoolMapper mapper;

    @Override
    public ResponseEntity<SchoolPageResponse> findAllSchools(Integer page, Integer size) {
        Page<SchoolData> result = service.findAll(PageRequest.of(page, size));
        return ResponseEntity.ok(new SchoolPageResponse()
                .items(mapper.toResponseList(result.getContent()))
                .page(result.getNumber())
                .size(result.getSize())
                .totalElements(result.getTotalElements())
                .totalPages(result.getTotalPages()));
    }

    @Override
    public ResponseEntity<SchoolResponse> getSchoolById(UUID id) {
        return ResponseEntity.ok(mapper.toResponse(service.get(id)));
    }

    @Override
    public ResponseEntity<SchoolResponse> createSchool(SchoolRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(mapper.toResponse(service.create(mapper.toInput(request))));
    }

    @Override
    public ResponseEntity<SchoolResponse> updateSchool(UUID id, SchoolRequest request) {
        return ResponseEntity.ok(mapper.toResponse(service.update(id, mapper.toInput(request))));
    }

    @Override
    public ResponseEntity<Void> deleteSchool(UUID id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
