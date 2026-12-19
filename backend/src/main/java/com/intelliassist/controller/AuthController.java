package com.intelliassist.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.intelliassist.dto.AuthResponse;
import com.intelliassist.dto.LoginRequest;
import com.intelliassist.dto.RegisterRequest;
import com.intelliassist.service.AuthService;

import jakarta.validation.Valid;

/**
 * @RestController = @Controller + @ResponseBody: return values are written as JSON.
 * @RequestMapping sets the common URL prefix. @Valid triggers Bean Validation on the request body.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }
}
