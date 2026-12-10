package com.gamelog.anomaly.dto;

import com.gamelog.anomaly.domain.Anomaly;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

import java.util.List;

/**
 * 异常记录相关 DTO。
 */
public final class AnomalyDtos {

    private AnomalyDtos() {
    }

    public record AnomalyQuery(
            String status,
            String severity,
            Long serverId,
            int page,
            int size) {

        public int offset() {
            return (page - 1) * size;
        }
    }

    public record AnomalyHandleRequest(
            @NotBlank(message = "不能为空")
            @Pattern(regexp = "ACKNOWLEDGED|RESOLVED",
                    message = "只能是 ACKNOWLEDGED 或 RESOLVED")
            String status) {
    }

    public record DetectionResult(int created, List<Anomaly> anomalies) {
    }

    public record AnomalyStats(long total, long open, long acknowledged,
                               long resolved, long critical) {
    }
}
