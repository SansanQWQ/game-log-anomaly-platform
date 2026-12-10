package com.gamelog.anomaly.service;

import com.gamelog.anomaly.common.BusinessException;
import com.gamelog.anomaly.common.PageResult;
import com.gamelog.anomaly.dao.GameServerDao;
import com.gamelog.anomaly.dao.LogEntryDao;
import com.gamelog.anomaly.domain.GameServer;
import com.gamelog.anomaly.domain.LogEntry;
import com.gamelog.anomaly.dto.LogDtos.LogIngestRequest;
import com.gamelog.anomaly.dto.LogDtos.LogQuery;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
public class LogService {

    private static final Set<String> LEVELS = Set.of("DEBUG", "INFO", "WARN", "ERROR", "FATAL");
    private static final int MAX_PAGE_SIZE = 100;

    private final LogEntryDao logEntryDao;
    private final GameServerDao serverDao;

    public LogService(LogEntryDao logEntryDao, GameServerDao serverDao) {
        this.logEntryDao = logEntryDao;
        this.serverDao = serverDao;
    }

    @Transactional
    public LogEntry ingest(LogIngestRequest request) {
        LogEntry log = buildLog(request);
        Long id = logEntryDao.insert(log);
        log.setId(id);
        return log;
    }

    @Transactional
    public int ingestBatch(List<LogIngestRequest> requests) {
        if (requests == null || requests.isEmpty()) {
            return 0;
        }
        if (requests.size() > 500) {
            throw new BusinessException(400, "单次最多上报 500 条日志");
        }
        List<LogEntry> logs = new ArrayList<>(requests.size());
        for (LogIngestRequest request : requests) {
            logs.add(buildLog(request));
        }
        return logEntryDao.batchInsert(logs);
    }

    private LogEntry buildLog(LogIngestRequest request) {
        GameServer server = serverDao.findById(request.serverId());
        if (server == null) {
            throw BusinessException.notFound("服务器");
        }
        String level = request.level() == null ? "" : request.level().trim().toUpperCase();
        if (!LEVELS.contains(level)) {
            throw new BusinessException(400, "日志级别只能是 DEBUG、INFO、WARN、ERROR 或 FATAL");
        }
        String message = request.message() == null ? "" : request.message().trim();
        if (message.isEmpty()) {
            throw new BusinessException(400, "日志内容不能为空");
        }

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime logTime = request.logTime() == null ? now : request.logTime();
        if (logTime.isAfter(now)) {
            logTime = now;
        }

        LogEntry log = new LogEntry();
        log.setServerId(request.serverId());
        log.setServerName(server.getName());
        log.setLogTime(logTime);
        log.setLevel(level);
        log.setLogger(blankToNull(request.logger()));
        log.setMessage(message);
        log.setTraceId(blankToNull(request.traceId()));
        log.setPlayerId(blankToNull(request.playerId()));
        return log;
    }

    public PageResult<LogEntry> query(LogQuery query) {
        int page = Math.max(query.page(), 1);
        int size = Math.min(Math.max(query.size(), 1), MAX_PAGE_SIZE);
        if (query.startTime() != null && query.endTime() != null
                && query.startTime().isAfter(query.endTime())) {
            throw new BusinessException(400, "开始时间不能晚于结束时间");
        }
        LogQuery normalized = new LogQuery(query.serverId(), query.level(), query.keyword(),
                query.startTime(), query.endTime(), page, size);
        List<LogEntry> list = logEntryDao.find(normalized);
        long total = logEntryDao.count(normalized);
        return PageResult.of(list, total, page, size);
    }

    public LogEntry get(Long id) {
        LogEntry log = logEntryDao.findById(id);
        if (log == null) {
            throw BusinessException.notFound("日志");
        }
        return log;
    }

    @Transactional
    public void delete(Long id) {
        get(id);
        logEntryDao.deleteById(id);
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
