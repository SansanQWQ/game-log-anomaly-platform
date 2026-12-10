package com.gamelog.anomaly;

import com.gamelog.anomaly.dao.AnomalyDao;
import com.gamelog.anomaly.dao.AnomalyRuleDao;
import com.gamelog.anomaly.dao.GameServerDao;
import com.gamelog.anomaly.dao.LogEntryDao;
import com.gamelog.anomaly.domain.AnomalyRule;
import com.gamelog.anomaly.domain.GameServer;
import com.gamelog.anomaly.domain.LogEntry;
import com.gamelog.anomaly.dto.AnomalyDtos.DetectionResult;
import com.gamelog.anomaly.service.AnomalyDetectionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class AnomalyDetectionTest {

    @Autowired
    private AnomalyDetectionService detectionService;

    @Autowired
    private GameServerDao serverDao;

    @Autowired
    private AnomalyRuleDao ruleDao;

    @Autowired
    private LogEntryDao logEntryDao;

    @Autowired
    private AnomalyDao anomalyDao;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private GameServer server;

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("delete from anomalies");
        jdbcTemplate.update("delete from log_entries");
        jdbcTemplate.update("delete from anomaly_rules");
        jdbcTemplate.update("delete from game_servers");
        jdbcTemplate.update("delete from users");

        server = new GameServer();
        server.setName("测试服-01");
        server.setGameName("英雄联盟");
        server.setHost("10.0.0.1");
        server.setPort(7001);
        server.setRegion("华东");
        server.setStatus("ONLINE");
        server.setId(serverDao.insert(server));

        AnomalyRule rule = new AnomalyRule();
        rule.setName("错误日志风暴");
        rule.setRuleType("ERROR_COUNT");
        rule.setLevelFilter("ERROR");
        rule.setThreshold(3);
        rule.setWindowSeconds(300);
        rule.setSeverity("CRITICAL");
        rule.setEnabled(true);
        ruleDao.insert(rule);
    }

    @Test
    void shouldCreateAnomalyAndDeduplicateWithinCooldown() {
        insertErrors(5);

        DetectionResult first = detectionService.detect();
        assertThat(first.created()).isEqualTo(1);
        assertThat(first.anomalies().get(0).getMetricValue()).isEqualTo(5);
        assertThat(first.anomalies().get(0).getTitle()).contains("测试服-01");

        DetectionResult second = detectionService.detect();
        assertThat(second.created()).isZero();
        assertThat(anomalyDao.countAll()).isEqualTo(1);
    }

    @Test
    void shouldNotCreateAnomalyBelowThreshold() {
        insertErrors(2);

        DetectionResult result = detectionService.detect();

        assertThat(result.created()).isZero();
        assertThat(anomalyDao.countAll()).isZero();
    }

    @Test
    void keywordRuleShouldMatchMessage() {
        AnomalyRule keywordRule = new AnomalyRule();
        keywordRule.setName("OOM 检测");
        keywordRule.setRuleType("KEYWORD");
        keywordRule.setKeyword("OutOfMemoryError");
        keywordRule.setThreshold(1);
        keywordRule.setWindowSeconds(300);
        keywordRule.setSeverity("CRITICAL");
        keywordRule.setEnabled(true);
        ruleDao.insert(keywordRule);

        LogEntry log = new LogEntry();
        log.setServerId(server.getId());
        log.setLogTime(LocalDateTime.now().minusMinutes(1));
        log.setLevel("ERROR");
        log.setMessage("java.lang.OutOfMemoryError: Java heap space");
        logEntryDao.insert(log);

        DetectionResult result = detectionService.detect();

        // 只有 1 条 ERROR 日志，不满足"错误日志风暴"阈值 3，只会触发关键字规则
        assertThat(result.created()).isEqualTo(1);
        assertThat(result.anomalies())
                .extracting(a -> a.getType())
                .containsExactly("KEYWORD");
    }

    private void insertErrors(int count) {
        LocalDateTime now = LocalDateTime.now();
        for (int i = 0; i < count; i++) {
            LogEntry log = new LogEntry();
            log.setServerId(server.getId());
            log.setLogTime(now.minusMinutes(1));
            log.setLevel("ERROR");
            log.setMessage("请求处理失败 case=" + i);
            logEntryDao.insert(log);
        }
    }
}
