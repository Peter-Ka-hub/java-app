package com.example.demo.user.internal.web;

import com.example.demo.api.generated.model.UserRequest;
import com.example.demo.api.generated.model.UserResponse;
import com.example.demo.user.internal.service.UserData;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

import java.util.List;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface UserMapper {
    UserResponse toResponse(UserData data);

    List<UserResponse> toResponseList(List<UserData> data);

    @Mapping(target = "id", ignore = true)
    UserData toInput(UserRequest request);
}
