package com.example.demo.user.internal.web;

import com.example.demo.api.generated.api.AuthenticationApi;
import com.example.demo.api.generated.model.LoginRequest;
import com.example.demo.api.generated.model.RefreshRequest;
import com.example.demo.api.generated.model.TokenResponse;
import com.example.demo.user.internal.security.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
class AuthenticationController implements AuthenticationApi {
    private final AuthService auth;

    @Override
    public ResponseEntity<TokenResponse> login(LoginRequest request) {
        return response(auth.login(request.getEmail(), request.getPassword()));
    }

    @Override
    public ResponseEntity<TokenResponse> refresh(RefreshRequest request) {
        return response(auth.refresh(request.getRefreshToken()));
    }

    private ResponseEntity<TokenResponse> response(AuthService.TokenPair tokens) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(new TokenResponse(tokens.accessToken(), tokens.refreshToken(), tokens.expiresIn(), "Bearer"));
    }
}
