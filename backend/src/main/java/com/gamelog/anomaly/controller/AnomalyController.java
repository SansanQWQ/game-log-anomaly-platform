package com.gamelog.anomaly.controller;

import com.gamelog.anomaly.common.ApiResponse;
import com.gamelog.anomaly.common.CurrentUser;
import com.gamelog.anomaly.common.PageResult;
import com.gamelog.anomaly.domain.Anomaly;
import com.gamelog.anomaly.dto.AnomalyDtos.AnomalyHandleRequest;
import com.gamelog.anomaly.dto.AnomalyDtos.AnomalyQuery;
import com.gamelog.anomaly.dto.AnomalyDtos.AnomalyStats;
import com.gamelog.anomaly.dto.AnomalyDtos.DetectionResult;
import com.gamelog.anomaly.service.AnomalyDetectionService;
import com.gamelog.anomaly.service.AnomalyService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/anomalies")
public class AnomalyController {

    private final AnomalyService anomalyService;
    private final AnomalyDetectionService detectionService;

    public AnomalyController(AnomalyService anomalyService,
                             AnomalyDetectionService detectionService) {
        this.anomalyService = anomalyService;
        this.detectionService = detectionService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('anomaly:read')")
    public ApiResponse<PageResult<Anomaly>> query(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String severity,
            @RequestParam(required = false) Long serverId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(anomalyService.query(
                new AnomalyQuery(status, severity, serverId, page, size)));
    }

    @GetMapping("/stats")
    @PreAuthorize("hasAuthority('anomaly:read')")
    public ApiResponse<AnomalyStats> stats() {
        return ApiResponse.ok(anomalyService.stats());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('anomaly:read')")
    public ApiResponse<Anomaly> get(@PathVariable Long id) {
        return ApiResponse.ok(anomalyService.get(id));
    }

    @PatchMapping("/{id}/handle")
    @PreAuthorize("hasAuthority('anomaly:handle')")
    public ApiResponse<Anomaly> handle(@PathVariable Long id,
                                       @Valid @RequestBody AnomalyHandleRequest request) {
        return ApiResponse.ok(anomalyService.handle(
                id, request.status(), CurrentUser.username()));
    }

    /**
     * 手动触发一次异常检测（演示 / 运维排查用）。
     */
    @PostMapping("/detect")
    @PreAuthorize("hasAuthority('anomaly:handle')")
    public ApiResponse<DetectionResult> detect() {
        return ApiResponse.ok(detectionService.detect());
    }
}
