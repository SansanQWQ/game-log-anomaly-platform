package com.gamelog.anomaly.controller;

import com.gamelog.anomaly.common.ApiResponse;
import com.gamelog.anomaly.common.PageResult;
import com.gamelog.anomaly.domain.LogEntry;
import com.gamelog.anomaly.dto.LogDtos.LogBatchRequest;
import com.gamelog.anomaly.dto.LogDtos.LogIngestRequest;
import com.gamelog.anomaly.dto.LogDtos.LogQuery;
import com.gamelog.anomaly.service.LogService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 日志采集与检索接口。
 */
@RestController
@RequestMapping("/logs")
public class LogController {

    private final LogService logService;

    public LogController(LogService logService) {
        this.logService = logService;
    }

    @PostMapping
    @PreAuthorize("hasAuthority('log:write')")
    public ApiResponse<LogEntry> ingest(@Valid @RequestBody LogIngestRequest request) {
        return ApiResponse.ok(logService.ingest(request));
    }

    @PostMapping("/batch")
    @PreAuthorize("hasAuthority('log:write')")
    public ApiResponse<Map<String, Integer>> ingestBatch(
            @Valid @RequestBody LogBatchRequest request) {
        int count = logService.ingestBatch(request.logs());
        return ApiResponse.ok(Map.of("received", count));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('log:read')")
    public ApiResponse<PageResult<LogEntry>> query(
            @RequestParam(required = false) Long serverId,
            @RequestParam(required = false) String level,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime startTime,
            @RequestParam(required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endTime,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        LogQuery query = new LogQuery(serverId, level, keyword, startTime, endTime, page, size);
        return ApiResponse.ok(logService.query(query));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('log:read')")
    public ApiResponse<LogEntry> get(@PathVariable Long id) {
        return ApiResponse.ok(logService.get(id));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('log:delete')")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        logService.delete(id);
        return ApiResponse.ok();
    }
}
