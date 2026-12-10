package com.gamelog.anomaly.service;

import com.gamelog.anomaly.dao.AnomalyDao;
import com.gamelog.anomaly.dao.AnomalyRuleDao;
import com.gamelog.anomaly.dao.GameServerDao;
import com.gamelog.anomaly.dao.LogEntryDao;
import com.gamelog.anomaly.domain.Anomaly;
import com.gamelog.anomaly.domain.AnomalyRule;
import com.gamelog.anomaly.domain.GameServer;
import com.gamelog.anomaly.dto.AnomalyDtos.DetectionResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 规则化异常检测引擎。
 *
 * 支持的规则：
 *  - ERROR_COUNT：窗口内指定级别日志数量 >= 阈值
 *  - KEYWORD    ：窗口内包含关键字的日志数量 >= 阈值
 *  - LOG_RATE   ：窗口内日志总量 >= 阈值（日志量突增）
 */
@Service
public class AnomalyDetectionService {

    private static final Logger log = LoggerFactory.getLogger(AnomalyDetectionService.class);

    private final AnomalyRuleDao ruleDao;
    private final GameServerDao serverDao;
    private final AnomalyDao anomalyDao;
    private final LogEntryDao logEntryDao;
    private final long cooldownMinutes;

    public AnomalyDetectionService(AnomalyRuleDao ruleDao,
                                   GameServerDao serverDao,
                                   AnomalyDao anomalyDao,
                                   LogEntryDao logEntryDao,
                                   @Value("${app.detection.cooldown-minutes:10}") long cooldownMinutes) {
        this.ruleDao = ruleDao;
        this.serverDao = serverDao;
        this.anomalyDao = anomalyDao;
        this.logEntryDao = logEntryDao;
        this.cooldownMinutes = cooldownMinutes;
    }

    /** 定时扫描，默认每 30 秒一次。 */
    @Scheduled(fixedDelayString = "${app.detection.interval-ms:30000}")
    public void scheduledDetect() {
        try {
            detect();
        } catch (Exception e) {
            log.error("定时异常检测执行失败", e);
        }
    }

    public synchronized DetectionResult detect() {
        return doDetect(false, null);
    }

    /**
     * 忽略冷却时间，只针对指定服务器立即检测（用于"模拟故障"）。
     */
    public synchronized DetectionResult detectForServer(Long serverId) {
        return doDetect(true, serverId);
    }

    private DetectionResult doDetect(boolean ignoreCooldown, Long onlyServerId) {
        List<AnomalyRule> rules = ruleDao.findAll(true);
        if (rules.isEmpty()) {
            return new DetectionResult(0, List.of());
        }
        List<GameServer> servers = serverDao.findAll(null, null);
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime cooldownSince = now.minusMinutes(cooldownMinutes);
        List<Anomaly> created = new ArrayList<>();

        for (AnomalyRule rule : rules) {
            if (!Boolean.TRUE.equals(rule.getEnabled())) {
                continue;
            }
            int windowSeconds = rule.getWindowSeconds() == null ? 300 : rule.getWindowSeconds();
            LocalDateTime since = now.minusSeconds(windowSeconds);
            int threshold = rule.getThreshold() == null ? 1 : rule.getThreshold();

            for (GameServer server : servers) {
                if (onlyServerId != null && !onlyServerId.equals(server.getId())) {
                    continue;
                }
                long metric = metricOf(rule, server.getId(), since);
                if (metric < threshold) {
                    continue;
                }
                if (!ignoreCooldown
                        && anomalyDao.existsActive(server.getId(), rule.getId(), cooldownSince)) {
                    continue;
                }
                Anomaly anomaly = buildAnomaly(rule, server, (int) metric, windowSeconds, now);
                anomaly.setId(anomalyDao.insert(anomaly));
                created.add(anomaly);
            }
        }

        if (!created.isEmpty()) {
            log.info("异常检测完成，新增 {} 条异常", created.size());
        }
        return new DetectionResult(created.size(), created);
    }

    private long metricOf(AnomalyRule rule, Long serverId, LocalDateTime since) {
        return switch (rule.getRuleType()) {
            case "ERROR_COUNT" -> logEntryDao.countErrors(serverId, rule.getLevelFilter(), since);
            case "KEYWORD" -> rule.getKeyword() == null ? 0
                    : logEntryDao.countKeyword(serverId, rule.getKeyword(), since);
            case "LOG_RATE" -> logEntryDao.countByServerSince(serverId, since);
            default -> 0;
        };
    }

    private Anomaly buildAnomaly(AnomalyRule rule, GameServer server, int metric,
                                 int windowSeconds, LocalDateTime detectedAt) {
        Anomaly anomaly = new Anomaly();
        anomaly.setServerId(server.getId());
        anomaly.setServerName(server.getName());
        anomaly.setRuleId(rule.getId());
        anomaly.setRuleName(rule.getName());
        anomaly.setType(rule.getRuleType());
        anomaly.setSeverity(rule.getSeverity());
        anomaly.setTitle(server.getName() + " · " + rule.getName());
        anomaly.setDescription(describe(rule, metric, windowSeconds));
        anomaly.setMetricValue(metric);
        anomaly.setThreshold(rule.getThreshold());
        anomaly.setStatus("OPEN");
        anomaly.setDetectedAt(detectedAt);
        return anomaly;
    }

    private String describe(AnomalyRule rule, int metric, int windowSeconds) {
        int minutes = Math.max(1, windowSeconds / 60);
        return switch (rule.getRuleType()) {
            case "ERROR_COUNT" -> "近 " + minutes + " 分钟检测到 " + metric + " 条 "
                    + (rule.getLevelFilter() == null ? "ERROR/FATAL" : rule.getLevelFilter())
                    + " 级别日志，超过阈值 " + rule.getThreshold() + "，疑似服务异常。";
            case "KEYWORD" -> "近 " + minutes + " 分钟匹配到 " + metric + " 条包含关键字「"
                    + rule.getKeyword() + "」的日志，超过阈值 " + rule.getThreshold() + "。";
            case "LOG_RATE" -> "近 " + minutes + " 分钟采集到 " + metric
                    + " 条日志，超过阈值 " + rule.getThreshold() + "，疑似日志量突增。";
            default -> "触发规则：" + rule.getName();
        };
    }
}
