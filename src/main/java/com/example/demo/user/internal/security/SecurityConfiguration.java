package com.example.demo.user.internal.security;

import com.example.demo.api.error.ApiErrorResponse;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;

@Configuration(proxyBeanMethods = false)
@ConditionalOnWebApplication
class SecurityConfiguration {
    @Bean
    SecurityFilterChain apiSecurity(HttpSecurity http, AuthService auth, ObjectMapper json, Environment environment)
            throws Exception {
        AuthenticationEntryPoint unauthorized = (request, response, ex) -> {
            response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
            writeError(json, request, response, HttpStatus.UNAUTHORIZED, "Missing or invalid credentials");
        };
        AccessDeniedHandler forbidden = (request, response, ex) ->
                writeError(json, request, response, HttpStatus.FORBIDDEN, "Operation not permitted");

        return http
                .csrf(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(errors -> errors.authenticationEntryPoint(unauthorized).accessDeniedHandler(forbidden))
                .oauth2ResourceServer(resource -> resource.authenticationEntryPoint(unauthorized)
                        .accessDeniedHandler(forbidden)
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(token -> new ActorAuthentication(auth.verify(token)))))
                .authorizeHttpRequests(requests -> {
                    requests.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll();
                    requests.requestMatchers(HttpMethod.GET, "/api/ping").permitAll();
                    requests.requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/auth/refresh").permitAll();
                    if (environment.matchesProfiles("dev & !prod")) {
                        requests.requestMatchers(HttpMethod.GET, "/openapi.json", "/swagger-ui.html",
                                "/swagger-ui/**", "/v3/api-docs/**").permitAll();
                    }
                    requests.requestMatchers(HttpMethod.GET, "/actuator/health").hasRole("ADMIN");
                    requests.requestMatchers("/actuator", "/actuator/**").denyAll();
                    requests.requestMatchers(HttpMethod.POST, "/api/schools").denyAll();
                    requests.requestMatchers(HttpMethod.DELETE, "/api/schools/*").denyAll();
                    requests.requestMatchers(HttpMethod.PUT, "/api/schools/*").hasRole("ADMIN");
                    for (HttpMethod method : new HttpMethod[]{HttpMethod.POST, HttpMethod.PUT, HttpMethod.DELETE}) {
                        requests.requestMatchers(method, "/api/users", "/api/users/*", "/api/subjects", "/api/subjects/*")
                                .hasRole("ADMIN");
                        requests.requestMatchers(method, "/api/grades", "/api/grades/*").hasAnyRole("ADMIN", "TEACHER");
                    }
                    requests.requestMatchers("/api/**").authenticated();
                    requests.anyRequest().denyAll();
                }).build();
    }

    private static void writeError(ObjectMapper json, HttpServletRequest request, HttpServletResponse response,
                                   HttpStatus status, String message) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        json.writeValue(response.getOutputStream(), ApiErrorResponse.of(status, message, request.getRequestURI()));
    }
}
