package com.gamelog.anomaly.controller;

import com.gamelog.anomaly.common.ApiResponse;
import com.gamelog.anomaly.dto.AuthDtos.AuthResponse;
import com.gamelog.anomaly.dto.AuthDtos.LoginRequest;
import com.gamelog.anomaly.dto.AuthDtos.RegisterRequest;
import com.gamelog.anomaly.dto.AuthDtos.UserView;
import com.gamelog.anomaly.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 注册 / 登录 / 当前用户 / 登出。
 */
@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ApiResponse<UserView> register(@Valid @RequestBody RegisterRequest request) {
        return ApiResponse.ok(authService.register(request));
    }

    @PostMapping("/login")
    public ApiResponse<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok(authService.login(request));
    }

    @GetMapping("/current")
    public ApiResponse<UserView> current() {
        return ApiResponse.ok(authService.current());
    }

    /**
     * JWT 无状态，登出由客户端删除 token 即可。
     */
    @PostMapping("/logout")
    public ApiResponse<Void> logout() {
        return ApiResponse.ok();
    }
}
