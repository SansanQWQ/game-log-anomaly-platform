package com.gamelog.anomaly.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 认证相关 DTO。
 */
public final class AuthDtos {

    private AuthDtos() {
    }

    public record LoginRequest(
            @NotBlank(message = "不能为空") String username,
            @NotBlank(message = "不能为空") String password) {
    }

    public record RegisterRequest(
            @NotBlank(message = "不能为空")
            @Size(min = 3, max = 20, message = "长度必须在 3~20 个字符之间")
            String username,
            @NotBlank(message = "不能为空")
            @Size(min = 6, max = 32, message = "长度必须在 6~32 个字符之间")
            @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$", message = "必须同时包含字母和数字")
            String password,
            @Email(message = "格式不正确")
            @Size(max = 100, message = "长度不能超过 100 个字符")
            String email) {
    }

    public record UserView(Long id, String username, String email, String role) {
    }

    public record AuthResponse(String token, String tokenType, long expiresIn, UserView user) {
    }
}
