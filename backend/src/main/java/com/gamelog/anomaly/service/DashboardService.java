package com.gamelog.anomaly.service;

import com.gamelog.anomaly.dao.AnomalyDao;
import com.gamelog.anomaly.dao.GameServerDao;
import com.gamelog.anomaly.dao.LogEntryDao;
import com.gamelog.anomaly.domain.Anomaly;
import com.gamelog.anomaly.dto.DashboardDtos.DashboardSummary;
import com.gamelog.anomaly.dto.DashboardDtos.LevelCount;
import com.gamelog.anomaly.dto.DashboardDtos.ServerStat;
import com.gamelog.anomaly.dto.DashboardDtos.TrendPoint;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 监控看板统计。
 */
@Service
public class DashboardService {

    private static final DateTimeFormatter HOUR_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    private final GameServerDao serverDao;
    private final LogEntryDao logEntryDao;
    private final AnomalyDao anomalyDao;

    public DashboardService(GameServerDao serverDao,
                            LogEntryDao logEntryDao,
                            AnomalyDao anomalyDao) {
        this.serverDao = serverDao;
        this.logEntryDao = logEntryDao;
        this.anomalyDao = anomalyDao;
    }

    public DashboardSummary summary() {
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        return new DashboardSummary(
                serverDao.countAll(),
                serverDao.countByStatus("ONLINE"),
                logEntryDao.countAll(),
                logEntryDao.countSince(todayStart),
                logEntryDao.countErrorsSince(todayStart),
                anomalyDao.countOpen(),
                anomalyDao.countOpenBySeverity("CRITICAL"),
                anomalyDao.countSince(todayStart));
    }

    /**
     * 近 N 小时的日志量 / 错误量趋势，按小时聚合。
     */
    public List<TrendPoint> trend(int hours) {
        int safeHours = Math.min(Math.max(hours, 1), 168);
        LocalDateTime end = LocalDateTime.now().truncatedTo(ChronoUnit.HOURS);
        LocalDateTime start = end.minusHours(safeHours - 1L);

        Map<LocalDateTime, long[]> buckets = new LinkedHashMap<>();
        for (int i = 0; i < safeHours; i++) {
            buckets.put(start.plusHours(i), new long[]{0, 0});
        }

        for (LogEntryDao.TimeLevel row : logEntryDao.findTimeLevelSince(start)) {
            if (row.time() == null) {
                continue;
            }
            LocalDateTime bucket = row.time().truncatedTo(ChronoUnit.HOURS);
            long[] values = buckets.get(bucket);
            if (values == null) {
                continue;
            }
            values[0]++;
            if ("ERROR".equals(row.level()) || "FATAL".equals(row.level())) {
                values[1]++;
            }
        }

        List<TrendPoint> points = new ArrayList<>(buckets.size());
        buckets.forEach((time, values) ->
                points.add(new TrendPoint(time.format(HOUR_FORMAT), values[0], values[1])));
        return points;
    }

    public List<LevelCount> levelDistribution(int hours) {
        int safeHours = Math.min(Math.max(hours, 1), 168);
        return logEntryDao.countByLevel(LocalDateTime.now().minusHours(safeHours));
    }

    public List<ServerStat> topServers(int hours, int limit) {
        int safeHours = Math.min(Math.max(hours, 1), 168);
        int safeLimit = Math.min(Math.max(limit, 1), 20);
        return logEntryDao.countByServer(LocalDateTime.now().minusHours(safeHours), safeLimit);
    }

    public List<Anomaly> recentAnomalies(int limit) {
        int safeLimit = Math.min(Math.max(limit, 1), 20);
        return anomalyDao.findRecent(safeLimit);
    }
}
