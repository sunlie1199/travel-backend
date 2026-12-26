package com.travel.module.auth.controller;

import com.travel.common.result.R;
import com.travel.module.auth.dto.LoginRequest;
import com.travel.module.auth.dto.LoginResponse;
import com.travel.module.auth.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import com.travel.module.auth.security.TravelPrincipal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import java.util.Map;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @GetMapping("/me")
    public R<Map<String, String>> current(@AuthenticationPrincipal TravelPrincipal user) {
        return R.ok(Map.of("username", user.getUsername(), "role", user.role()));
    }

    @PostMapping("/login")
    public R<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        LoginResponse response = authService.login(request);
        return R.ok(response);
    }
}
