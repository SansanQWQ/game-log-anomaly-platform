package com.gamelog.anomaly.config;

import java.util.List;

/**
 * 角色 -> 细粒度权限映射。
 * 既保留 ROLE_XXX（hasRole），又提供权限点（hasAuthority），与课程示例保持一致。
 */
public final class RolePermissions {

    public static final String ADMIN = "ADMIN";
    public static final String ANALYST = "ANALYST";
    public static final String VIEWER = "VIEWER";

    private RolePermissions() {
    }

    public static List<String> permissionsOf(String role) {
        String normalized = role == null ? VIEWER : role.toUpperCase();
        return switch (normalized) {
            case ADMIN -> List.of(
                    "log:read", "log:write", "log:delete",
                    "server:read", "server:write",
                    "anomaly:read", "anomaly:handle",
                    "rule:read", "rule:write",
                    "user:manage");
            case ANALYST -> List.of(
                    "log:read", "log:write",
                    "server:read",
                    "anomaly:read", "anomaly:handle",
                    "rule:read");
            default -> List.of(
                    "log:read", "server:read", "anomaly:read", "rule:read");
        };
    }

    public static boolean isValid(String role) {
        return ADMIN.equals(role) || ANALYST.equals(role) || VIEWER.equals(role);
    }
}
