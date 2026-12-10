package com.gamelog.anomaly.dao;

import com.gamelog.anomaly.domain.Anomaly;
import com.gamelog.anomaly.dto.AnomalyDtos.AnomalyQuery;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public interface AnomalyDao {

    Long insert(Anomaly anomaly);

    Anomaly findById(Long id);

    List<Anomaly> findPage(AnomalyQuery query);

    long count(AnomalyQuery query);

    int updateStatus(Long id, String status, String handledBy);

    boolean existsActive(Long serverId, Long ruleId, LocalDateTime since);

    List<Anomaly> findRecent(int limit);

    long countAll();

    long countOpen();

    long countOpenBySeverity(String severity);

    long countSince(LocalDateTime since);

    Map<String, Long> countByStatus();

    int deleteAll();

    int deleteByServer(Long serverId);
}
