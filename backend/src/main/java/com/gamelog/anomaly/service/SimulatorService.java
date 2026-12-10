package com.gamelog.anomaly.service;

import com.gamelog.anomaly.common.BusinessException;
import com.gamelog.anomaly.dao.AnomalyDao;
import com.gamelog.anomaly.dao.GameServerDao;
import com.gamelog.anomaly.dao.LogEntryDao;
import com.gamelog.anomaly.domain.GameServer;
import com.gamelog.anomaly.domain.LogEntry;
import com.gamelog.anomaly.dto.AnomalyDtos.DetectionResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 演示用日志/故障模拟器：让没有真实游戏服务器的情况下也能展示完整链路。
 */
@Service
public class SimulatorService {

    private final GameServerDao serverDao;
    private final LogEntryDao logEntryDao;
    private final AnomalyDao anomalyDao;
    private final LogSampleGenerator generator;
    private final AnomalyDetectionService detectionService;
    private final Random random = new Random();

    public SimulatorService(GameServerDao serverDao,
                            LogEntryDao logEntryDao,
                            AnomalyDao anomalyDao,
                            LogSampleGenerator generator,
                            AnomalyDetectionService detectionService) {
        this.serverDao = serverDao;
        this.logEntryDao = logEntryDao;
        this.anomalyDao = anomalyDao;
        this.generator = generator;
        this.detectionService = detectionService;
    }

    @Transactional
    public int generateLogs(int count, Long serverId) {
        int safeCount = Math.min(Math.max(count, 1), 500);
        GameServer server = resolveServer(serverId);
        LocalDateTime now = LocalDateTime.now();
        List<LogEntry> logs = new ArrayList<>(safeCount);
        for (int i = 0; i < safeCount; i++) {
            logs.add(generator.randomLog(server, now.minusSeconds(random.nextInt(600)), random));
        }
        return logEntryDao.batchInsert(logs);
    }

    /**
     * 注入一次故障（OOM + 超时 + 进程退出），立即触发检测。
     * 忽略冷却时间，保证每次点击都能看到新异常。
     */
    @Transactional
    public DetectionResult simulateIncident(Long serverId) {
        GameServer server = resolveServer(serverId);
        List<LogEntry> logs = generator.incidentLogs(server, LocalDateTime.now());
        logEntryDao.batchInsert(logs);
        return detectionService.detectForServer(server.getId());
    }

    @Transactional
    public void resetDemoData() {
        anomalyDao.deleteAll();
        logEntryDao.deleteAll();
    }

    private GameServer resolveServer(Long serverId) {
        if (serverId != null) {
            GameServer server = serverDao.findById(serverId);
            if (server == null) {
                throw BusinessException.notFound("服务器");
            }
            return server;
        }
        List<GameServer> servers = serverDao.findAll(null, null);
        if (servers.isEmpty()) {
            throw new BusinessException(400, "暂无游戏服务器，请先创建服务器");
        }
        return servers.get(random.nextInt(servers.size()));
    }
}
