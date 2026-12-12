package com.example.demo.grade.internal.adapter.in.web;

import com.example.demo.api.generated.api.GradesApi;
import com.example.demo.api.generated.model.GradePageResponse;
import com.example.demo.api.generated.model.GradeRequest;
import com.example.demo.api.generated.model.GradeResponse;
import com.example.demo.grade.internal.application.GradeService;
import com.example.demo.grade.internal.domain.Grade;
import com.example.demo.shared.CurrentActor;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class GradeController implements GradesApi {
    private final GradeService service;
    private final GradeMapper mapper;
    private final CurrentActor actor;

    @Override
    public ResponseEntity<GradePageResponse> findAllGrades(Integer page, Integer size) {
        Page<Grade> result = service.findAll(actor.get(), PageRequest.of(page, size));
        return ResponseEntity.ok(new GradePageResponse()
                .items(mapper.toResponseList(result.getContent()))
                .page(result.getNumber())
                .size(result.getSize())
                .totalElements(result.getTotalElements())
                .totalPages(result.getTotalPages()));
    }

    @Override
    public ResponseEntity<GradeResponse> getGradeById(UUID id) {
        return ResponseEntity.ok(mapper.toResponse(service.get(actor.get(), id)));
    }

    @Override
    public ResponseEntity<GradeResponse> createGrade(GradeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(mapper.toResponse(service.create(actor.get(), mapper.toInput(request))));
    }

    @Override
    public ResponseEntity<GradeResponse> updateGrade(UUID id, GradeRequest request) {
        return ResponseEntity.ok(mapper.toResponse(service.update(actor.get(), id, mapper.toInput(request))));
    }

    @Override
    public ResponseEntity<Void> deleteGrade(UUID id) {
        service.delete(actor.get(), id);
        return ResponseEntity.noContent().build();
    }
}
