package com.example.demo.subject.internal.adapter.in.web;

import com.example.demo.api.generated.model.SubjectRequest;
import com.example.demo.api.generated.model.SubjectResponse;
import com.example.demo.subject.internal.application.SubjectCommand;
import com.example.demo.subject.internal.domain.Subject;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

import java.util.List;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface SubjectMapper {
    SubjectResponse toResponse(Subject data);

    List<SubjectResponse> toResponseList(List<Subject> data);

    SubjectCommand toInput(SubjectRequest request);
}
