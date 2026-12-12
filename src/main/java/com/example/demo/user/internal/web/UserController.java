package com.example.demo.user.internal.web;

import com.example.demo.api.generated.api.UsersApi;
import com.example.demo.api.generated.model.UserPageResponse;
import com.example.demo.api.generated.model.UserRequest;
import com.example.demo.api.generated.model.UserResponse;
import com.example.demo.user.internal.service.UserService;
import com.example.demo.user.internal.service.UserData;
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
public class UserController implements UsersApi {
    private final UserService service;
    private final UserMapper mapper;
    private final CurrentActor actor;

    @Override
    public ResponseEntity<UserPageResponse> findAllUsers(Integer page, Integer size) {
        Page<UserData> result = service.findAll(actor.get(), PageRequest.of(page, size));
        return ResponseEntity.ok(new UserPageResponse()
                .items(mapper.toResponseList(result.getContent()))
                .page(result.getNumber())
                .size(result.getSize())
                .totalElements(result.getTotalElements())
                .totalPages(result.getTotalPages()));
    }

    @Override
    public ResponseEntity<UserResponse> getUserById(UUID id) {
        return ResponseEntity.ok(mapper.toResponse(service.get(actor.get(), id)));
    }

    @Override
    public ResponseEntity<UserResponse> createUser(UserRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(mapper.toResponse(service.create(actor.get(), mapper.toInput(request), request.getPassword())));
    }

    @Override
    public ResponseEntity<UserResponse> updateUser(UUID id, UserRequest request) {
        return ResponseEntity.ok(mapper.toResponse(service.update(actor.get(), id, mapper.toInput(request), request.getPassword())));
    }

    @Override
    public ResponseEntity<Void> deleteUser(UUID id) {
        service.delete(actor.get(), id);
        return ResponseEntity.noContent().build();
    }
}
