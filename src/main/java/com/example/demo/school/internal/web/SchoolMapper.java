package com.example.demo.school.internal.web;

import com.example.demo.api.generated.model.SchoolRequest;
import com.example.demo.api.generated.model.SchoolResponse;
import com.example.demo.school.internal.service.SchoolData;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

import java.util.List;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface SchoolMapper {
    SchoolResponse toResponse(SchoolData data);

    List<SchoolResponse> toResponseList(List<SchoolData> data);

    @Mapping(target = "id", ignore = true)
    SchoolData toInput(SchoolRequest request);
}
