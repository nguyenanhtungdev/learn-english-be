package org.erp.learnenglishbe.controller;

import lombok.AllArgsConstructor;
import org.erp.learnenglishbe.dto.request.AuthLoginRequest;
import org.erp.learnenglishbe.dto.request.AuthRegisterRequest;
import org.erp.learnenglishbe.dto.response.AuthLoginResponse;
import org.erp.learnenglishbe.dto.response.common.ApiResponse;
import org.erp.learnenglishbe.service.AuthService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
@AllArgsConstructor
public class AuthController {

    private final AuthService authService;
    @PostMapping("/register")
    public ApiResponse<String> register(@RequestBody AuthRegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    public ApiResponse<AuthLoginResponse> login(@RequestBody AuthLoginRequest request) {
        return authService.login(request);
    }
}