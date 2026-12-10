package com.gamelog.anomaly.config;

import com.gamelog.anomaly.dao.AnomalyRuleDao;
import com.gamelog.anomaly.dao.GameServerDao;
import com.gamelog.anomaly.dao.LogEntryDao;
import com.gamelog.anomaly.dao.UserDao;
import com.gamelog.anomaly.domain.AnomalyRule;
import com.gamelog.anomaly.domain.GameServer;
import com.gamelog.anomaly.domain.LogEntry;
import com.gamelog.anomaly.dto.AnomalyDtos.DetectionResult;
import com.gamelog.anomaly.service.AnomalyDetectionService;
import com.gamelog.anomaly.service.LogSampleGenerator;
import com.gamelog.anomaly.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 首次启动时初始化演示数据：
 * 演示账号、游戏服务器、检测规则、近 24 小时日志和一次故障样本。
 */
@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class DataInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UserDao userDao;
    private final UserService userService;
    private final GameServerDao serverDao;
    private final AnomalyRuleDao ruleDao;
    private final LogEntryDao logEntryDao;
    private final LogSampleGenerator generator;
    private final AnomalyDetectionService detectionService;

    public DataInitializer(UserDao userDao,
                           UserService userService,
                           GameServerDao serverDao,
                           AnomalyRuleDao ruleDao,
                           LogEntryDao logEntryDao,
                           LogSampleGenerator generator,
                           AnomalyDetectionService detectionService) {
        this.userDao = userDao;
        this.userService = userService;
        this.serverDao = serverDao;
        this.ruleDao = ruleDao;
        this.logEntryDao = logEntryDao;
        this.generator = generator;
        this.detectionService = detectionService;
    }

    @Override
    public void run(ApplicationArguments args) {
        seedUsers();
        seedServers();
        seedRules();
        if (logEntryDao.countAll() == 0) {
            seedLogs();
        }
        DetectionResult result = detectionService.detect();
        log.info("演示数据初始化完成：用户 {} 个，服务器 {} 台，规则 {} 条，日志 {} 条，本次新增异常 {} 条",
                userDao.count(), serverDao.countAll(), ruleDao.count(),
                logEntryDao.countAll(), result.created());
    }

    private void seedUsers() {
        if (userDao.count() > 0) {
            return;
        }
        userService.createUser("admin", "admin123", "admin@gamelog.local", "ADMIN");
        userService.createUser("analyst", "analyst123", "analyst@gamelog.local", "ANALYST");
        userService.createUser("viewer", "viewer123", "viewer@gamelog.local", "VIEWER");
    }

    private void seedServers() {
        if (serverDao.countAll() > 0) {
            return;
        }
        serverDao.insert(server("艾欧尼亚-01", "英雄联盟", "10.20.1.11", 7001,
                "华东", "ONLINE", "英雄联盟一区主节点，承载排位与匹配流量"));
        serverDao.insert(server("诺克萨斯-02", "英雄联盟", "10.20.1.12", 7002,
                "华北", "ONLINE", "英雄联盟二区节点"));
        serverDao.insert(server("王者峡谷-01", "王者荣耀", "10.20.2.21", 8001,
                "华南", "ONLINE", "王者荣耀核心对局服"));
        serverDao.insert(server("沙漠灰-01", "穿越火线", "10.20.3.31", 9001,
                "西南", "MAINTENANCE", "计划内停机维护中"));
        serverDao.insert(server("天空岛-01", "原神", "10.20.4.41", 10001,
                "华东", "OFFLINE", "灰度节点，已下线"));
    }

    private GameServer server(String name, String game, String host, int port,
                              String region, String status, String description) {
        GameServer server = new GameServer();
        server.setName(name);
        server.setGameName(game);
        server.setHost(host);
        server.setPort(port);
        server.setRegion(region);
        server.setStatus(status);
        server.setDescription(description);
        return server;
    }

    private void seedRules() {
        if (ruleDao.count() > 0) {
            return;
        }
        ruleDao.insert(rule("错误日志风暴", "ERROR_COUNT", "ERROR", null, 5, 300,
                "CRITICAL", "5 分钟内 ERROR 日志超过 5 条即判定为服务异常"));
        ruleDao.insert(rule("致命错误告警", "ERROR_COUNT", "FATAL", null, 1, 300,
                "CRITICAL", "出现任意 FATAL 日志立即告警"));
        ruleDao.insert(rule("内存溢出检测", "KEYWORD", null, "OutOfMemoryError", 1, 300,
                "CRITICAL", "日志中出现 OOM 关键字"));
        ruleDao.insert(rule("连接超时检测", "KEYWORD", null, "timeout", 10, 300,
                "WARNING", "5 分钟内 timeout 关键字超过 10 次"));
        ruleDao.insert(rule("日志量突增", "LOG_RATE", null, null, 300, 300,
                "WARNING", "5 分钟内日志总量超过 300 条"));
    }

    private AnomalyRule rule(String name, String type, String levelFilter, String keyword,
                             int threshold, int windowSeconds, String severity,
                             String description) {
        AnomalyRule rule = new AnomalyRule();
        rule.setName(name);
        rule.setRuleType(type);
        rule.setLevelFilter(levelFilter);
        rule.setKeyword(keyword);
        rule.setThreshold(threshold);
        rule.setWindowSeconds(windowSeconds);
        rule.setSeverity(severity);
        rule.setEnabled(true);
        rule.setDescription(description);
        return rule;
    }

    private void seedLogs() {
        List<GameServer> servers = serverDao.findAll(null, null);
        if (servers.isEmpty()) {
            return;
        }
        Random random = new Random(20261210L);
        LocalDateTime now = LocalDateTime.now();
        List<LogEntry> logs = new ArrayList<>();

        // 近 24 小时的基础日志，制造自然的流量曲线
        for (int i = 0; i < 720; i++) {
            GameServer server = servers.get(random.nextInt(servers.size()));
            LocalDateTime time = now.minusMinutes(random.nextInt(24 * 60));
            logs.add(generator.randomLog(server, time, random));
        }

        // 给第一台服务器注入一次故障，保证首次打开看板就能看到异常
        logs.addAll(generator.incidentLogs(servers.get(0), now));
        logEntryDao.batchInsert(logs);
    }
}
