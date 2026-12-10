package com.example.demo.grade.internal.adapter.in.web;

import com.example.demo.api.generated.model.GradeRequest;
import com.example.demo.api.generated.model.GradeResponse;
import com.example.demo.grade.internal.application.GradeCommand;
import com.example.demo.grade.internal.domain.Grade;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

import java.util.List;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface GradeMapper {
    GradeResponse toResponse(Grade data);

    List<GradeResponse> toResponseList(List<Grade> data);

    GradeCommand toInput(GradeRequest request);
}
