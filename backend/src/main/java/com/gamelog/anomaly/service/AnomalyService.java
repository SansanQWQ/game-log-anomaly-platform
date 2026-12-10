package com.gamelog.anomaly.service;

import com.gamelog.anomaly.common.BusinessException;
import com.gamelog.anomaly.common.PageResult;
import com.gamelog.anomaly.dao.AnomalyDao;
import com.gamelog.anomaly.domain.Anomaly;
import com.gamelog.anomaly.dto.AnomalyDtos.AnomalyQuery;
import com.gamelog.anomaly.dto.AnomalyDtos.AnomalyStats;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class AnomalyService {

    private static final Set<String> HANDLE_STATUSES = Set.of("ACKNOWLEDGED", "RESOLVED");

    private final AnomalyDao anomalyDao;

    public AnomalyService(AnomalyDao anomalyDao) {
        this.anomalyDao = anomalyDao;
    }

    public PageResult<Anomaly> query(AnomalyQuery query) {
        int page = Math.max(query.page(), 1);
        int size = Math.min(Math.max(query.size(), 1), 100);
        AnomalyQuery normalized = new AnomalyQuery(
                query.status(), query.severity(), query.serverId(), page, size);
        List<Anomaly> list = anomalyDao.findPage(normalized);
        long total = anomalyDao.count(normalized);
        return PageResult.of(list, total, page, size);
    }

    public Anomaly get(Long id) {
        Anomaly anomaly = anomalyDao.findById(id);
        if (anomaly == null) {
            throw BusinessException.notFound("异常记录");
        }
        return anomaly;
    }

    @Transactional
    public Anomaly handle(Long id, String status, String handledBy) {
        Anomaly anomaly = get(id);
        String normalized = status == null ? "" : status.trim().toUpperCase();
        if (!HANDLE_STATUSES.contains(normalized)) {
            throw new BusinessException(400, "处理状态只能是 ACKNOWLEDGED 或 RESOLVED");
        }
        if ("RESOLVED".equals(anomaly.getStatus())) {
            throw BusinessException.conflict("该异常已处理完成，无需重复操作");
        }
        anomalyDao.updateStatus(id, normalized, handledBy);
        return get(id);
    }

    public AnomalyStats stats() {
        Map<String, Long> byStatus = anomalyDao.countByStatus();
        long open = byStatus.getOrDefault("OPEN", 0L);
        long acknowledged = byStatus.getOrDefault("ACKNOWLEDGED", 0L);
        long resolved = byStatus.getOrDefault("RESOLVED", 0L);
        long critical = anomalyDao.countOpenBySeverity("CRITICAL");
        return new AnomalyStats(open + acknowledged + resolved, open, acknowledged, resolved, critical);
    }
}
