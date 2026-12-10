package com.example.demo.subject.internal.adapter.in.web;

import com.example.demo.api.generated.api.SubjectsApi;
import com.example.demo.api.generated.model.SubjectPageResponse;
import com.example.demo.api.generated.model.SubjectRequest;
import com.example.demo.api.generated.model.SubjectResponse;
import com.example.demo.subject.internal.application.SubjectService;
import com.example.demo.subject.internal.domain.Subject;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class SubjectController implements SubjectsApi {
    private final SubjectService service;
    private final SubjectMapper mapper;

    @Override
    public ResponseEntity<SubjectPageResponse> findAllSubjects(Integer page, Integer size) {
        Page<Subject> result = service.findAll(PageRequest.of(page, size));
        return ResponseEntity.ok(new SubjectPageResponse()
                .items(mapper.toResponseList(result.getContent()))
                .page(result.getNumber())
                .size(result.getSize())
                .totalElements(result.getTotalElements())
                .totalPages(result.getTotalPages()));
    }

    @Override
    public ResponseEntity<SubjectResponse> getSubjectById(UUID id) {
        return ResponseEntity.ok(mapper.toResponse(service.get(id)));
    }

    @Override
    public ResponseEntity<SubjectResponse> createSubject(SubjectRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(mapper.toResponse(service.create(mapper.toInput(request))));
    }

    @Override
    public ResponseEntity<SubjectResponse> updateSubject(UUID id, SubjectRequest request) {
        return ResponseEntity.ok(mapper.toResponse(service.update(id, mapper.toInput(request))));
    }

    @Override
    public ResponseEntity<Void> deleteSubject(UUID id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
