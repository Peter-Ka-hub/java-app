package com.example.demo.subject.internal.adapter.in.web;

import com.example.demo.api.generated.api.SubjectsApi;
import com.example.demo.api.generated.model.SubjectPageResponse;
import com.example.demo.api.generated.model.SubjectRequest;
import com.example.demo.api.generated.model.SubjectResponse;
import com.example.demo.subject.internal.application.SubjectService;
import com.example.demo.subject.internal.domain.Subject;
import com.example.demo.shared.CurrentActor;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class SubjectController implements SubjectsApi {
    private final SubjectService service;
    private final SubjectMapper mapper;
    private final CurrentActor actor;

    @Override
    public ResponseEntity<SubjectPageResponse> findAllSubjects(Integer page, Integer size) {
        var viewer = actor.get();
        Page<Subject> result = service.findAll(viewer, PageRequest.of(page, size));
        var responses = mapper.toResponseList(result.getContent());
        if (viewer.isStudent()) {
            responses.forEach(response -> response.studentIds(Set.of(viewer.id())));
        }
        return ResponseEntity.ok(new SubjectPageResponse()
                .items(responses)
                .page(result.getNumber())
                .size(result.getSize())
                .totalElements(result.getTotalElements())
                .totalPages(result.getTotalPages()));
    }

    @Override
    public ResponseEntity<SubjectResponse> getSubjectById(UUID id) {
        var viewer = actor.get();
        var response = mapper.toResponse(service.get(viewer, id));
        if (viewer.isStudent()) {
            response.studentIds(Set.of(viewer.id()));
        }
        return ResponseEntity.ok(response);
    }

    @Override
    public ResponseEntity<SubjectResponse> createSubject(SubjectRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(mapper.toResponse(service.create(actor.get(), mapper.toInput(request))));
    }

    @Override
    public ResponseEntity<SubjectResponse> updateSubject(UUID id, SubjectRequest request) {
        return ResponseEntity.ok(mapper.toResponse(service.update(actor.get(), id, mapper.toInput(request))));
    }

    @Override
    public ResponseEntity<Void> deleteSubject(UUID id) {
        service.delete(actor.get(), id);
        return ResponseEntity.noContent().build();
    }
}
