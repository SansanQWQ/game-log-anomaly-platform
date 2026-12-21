package com.gamelog.anomaly.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * 用户权限管理 DTO。
 */
public final class UserDtos {

    private UserDtos() {
    }

    public record UpdateRoleRequest(
            @NotBlank(message = "不能为空")
            @Pattern(regexp = "ADMIN|ANALYST|VIEWER", message = "只能是 ADMIN、ANALYST 或 VIEWER")
            String role) {
    }
}
