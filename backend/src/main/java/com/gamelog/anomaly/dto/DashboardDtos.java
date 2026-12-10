package com.gamelog.anomaly.dto;

/**
 * 看板统计 DTO。
 */
public final class DashboardDtos {

    private DashboardDtos() {
    }

    public record DashboardSummary(
            long serverTotal,
            long serverOnline,
            long logTotal,
            long logToday,
            long errorToday,
            long openAnomalies,
            long criticalAnomalies,
            long todayAnomalies) {
    }

    public record TrendPoint(String time, long total, long error) {
    }

    public record LevelCount(String level, long count) {
    }

    public record ServerStat(Long serverId, String serverName, long total, long errors) {
    }
}
