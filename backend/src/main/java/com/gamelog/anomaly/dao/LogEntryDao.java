package com.gamelog.anomaly.dao;

import com.gamelog.anomaly.domain.LogEntry;
import com.gamelog.anomaly.dto.DashboardDtos.LevelCount;
import com.gamelog.anomaly.dto.DashboardDtos.ServerStat;
import com.gamelog.anomaly.dto.LogDtos.LogQuery;

import java.time.LocalDateTime;
import java.util.List;

public interface LogEntryDao {

    Long insert(LogEntry log);

    int batchInsert(List<LogEntry> logs);

    List<LogEntry> find(LogQuery query);

    long count(LogQuery query);

    LogEntry findById(Long id);

    int deleteById(Long id);

    int deleteAll();

    long countAll();

    long countSince(LocalDateTime since);

    long countErrorsSince(LocalDateTime since);

    long countErrors(Long serverId, String levelFilter, LocalDateTime since);

    long countKeyword(Long serverId, String keyword, LocalDateTime since);

    long countByServerSince(Long serverId, LocalDateTime since);

    long countByServer(Long serverId);

    List<TimeLevel> findTimeLevelSince(LocalDateTime since);

    List<LevelCount> countByLevel(LocalDateTime since);

    List<ServerStat> countByServer(LocalDateTime since, int limit);

    /** 仪表盘趋势用的轻量投影。 */
    record TimeLevel(LocalDateTime time, String level) {
    }
}
