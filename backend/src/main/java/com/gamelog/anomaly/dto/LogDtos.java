package com.gamelog.anomaly.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 日志采集与查询 DTO。
 */
public final class LogDtos {

    private LogDtos() {
    }

    public record LogIngestRequest(
            @NotNull(message = "不能为空") Long serverId,
            @NotBlank(message = "不能为空") String level,
            @Size(max = 64, message = "长度不能超过 64 个字符") String logger,
            @NotBlank(message = "不能为空")
            @Size(max = 1000, message = "长度不能超过 1000 个字符") String message,
            LocalDateTime logTime,
            @Size(max = 64, message = "长度不能超过 64 个字符") String traceId,
            @Size(max = 64, message = "长度不能超过 64 个字符") String playerId) {
    }

    public record LogBatchRequest(
            @NotEmpty(message = "不能为空")
            @Size(max = 500, message = "单次最多上报 500 条日志")
            List<@Valid LogIngestRequest> logs) {
    }

    public record LogQuery(
            Long serverId,
            String level,
            String keyword,
            LocalDateTime startTime,
            LocalDateTime endTime,
            int page,
            int size) {

        public int offset() {
            return (page - 1) * size;
        }
    }
}
