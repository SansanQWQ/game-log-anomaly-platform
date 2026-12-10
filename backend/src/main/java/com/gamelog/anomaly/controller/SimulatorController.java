package com.gamelog.anomaly.controller;

import com.gamelog.anomaly.common.ApiResponse;
import com.gamelog.anomaly.dto.AnomalyDtos.DetectionResult;
import com.gamelog.anomaly.service.SimulatorService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 演示辅助接口：模拟日志上报、注入故障、重置演示数据。
 */
@RestController
@RequestMapping("/simulator")
public class SimulatorController {

    private final SimulatorService simulatorService;

    public SimulatorController(SimulatorService simulatorService) {
        this.simulatorService = simulatorService;
    }

    @PostMapping("/logs")
    @PreAuthorize("hasAuthority('log:write')")
    public ApiResponse<Map<String, Integer>> generateLogs(
            @RequestParam(defaultValue = "50") int count,
            @RequestParam(required = false) Long serverId) {
        int generated = simulatorService.generateLogs(count, serverId);
        return ApiResponse.ok(Map.of("generated", generated));
    }

    @PostMapping("/incident")
    @PreAuthorize("hasAuthority('anomaly:handle')")
    public ApiResponse<DetectionResult> incident(
            @RequestParam(required = false) Long serverId) {
        return ApiResponse.ok(simulatorService.simulateIncident(serverId));
    }

    @PostMapping("/reset")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> reset() {
        simulatorService.resetDemoData();
        return ApiResponse.ok();
    }
}
