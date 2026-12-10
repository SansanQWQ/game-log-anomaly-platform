package com.gamelog.anomaly.controller;

import com.gamelog.anomaly.common.ApiResponse;
import com.gamelog.anomaly.domain.Anomaly;
import com.gamelog.anomaly.dto.DashboardDtos.DashboardSummary;
import com.gamelog.anomaly.dto.DashboardDtos.LevelCount;
import com.gamelog.anomaly.dto.DashboardDtos.ServerStat;
import com.gamelog.anomaly.dto.DashboardDtos.TrendPoint;
import com.gamelog.anomaly.service.DashboardService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/summary")
    public ApiResponse<DashboardSummary> summary() {
        return ApiResponse.ok(dashboardService.summary());
    }

    @GetMapping("/trend")
    public ApiResponse<List<TrendPoint>> trend(
            @RequestParam(defaultValue = "24") int hours) {
        return ApiResponse.ok(dashboardService.trend(hours));
    }

    @GetMapping("/level-distribution")
    public ApiResponse<List<LevelCount>> levelDistribution(
            @RequestParam(defaultValue = "24") int hours) {
        return ApiResponse.ok(dashboardService.levelDistribution(hours));
    }

    @GetMapping("/top-servers")
    public ApiResponse<List<ServerStat>> topServers(
            @RequestParam(defaultValue = "24") int hours,
            @RequestParam(defaultValue = "6") int limit) {
        return ApiResponse.ok(dashboardService.topServers(hours, limit));
    }

    @GetMapping("/recent-anomalies")
    public ApiResponse<List<Anomaly>> recentAnomalies(
            @RequestParam(defaultValue = "6") int limit) {
        return ApiResponse.ok(dashboardService.recentAnomalies(limit));
    }
}
