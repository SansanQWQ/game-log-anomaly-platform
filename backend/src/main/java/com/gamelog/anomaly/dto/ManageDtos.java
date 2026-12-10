package com.gamelog.anomaly.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 服务器与规则维护 DTO。
 */
public final class ManageDtos {

    private ManageDtos() {
    }

    public record ServerRequest(
            @NotBlank(message = "不能为空")
            @Size(max = 64, message = "长度不能超过 64 个字符") String name,
            @NotBlank(message = "不能为空")
            @Size(max = 64, message = "长度不能超过 64 个字符") String gameName,
            @NotBlank(message = "不能为空")
            @Size(max = 64, message = "长度不能超过 64 个字符") String host,
            @NotNull(message = "不能为空")
            @Min(value = 1, message = "必须在 1~65535 之间")
            @Max(value = 65535, message = "必须在 1~65535 之间") Integer port,
            @Size(max = 32, message = "长度不能超过 32 个字符") String region,
            String status,
            @Size(max = 255, message = "长度不能超过 255 个字符") String description) {
    }

    public record RuleRequest(
            @NotBlank(message = "不能为空")
            @Size(max = 100, message = "长度不能超过 100 个字符") String name,
            @NotBlank(message = "不能为空") String ruleType,
            String levelFilter,
            @Size(max = 100, message = "长度不能超过 100 个字符") String keyword,
            @NotNull(message = "不能为空")
            @Min(value = 1, message = "必须大于 0") Integer threshold,
            @NotNull(message = "不能为空")
            @Min(value = 30, message = "不能小于 30 秒")
            @Max(value = 86400, message = "不能大于 86400 秒") Integer windowSeconds,
            @NotBlank(message = "不能为空") String severity,
            Boolean enabled,
            @Size(max = 255, message = "长度不能超过 255 个字符") String description) {
    }
}
