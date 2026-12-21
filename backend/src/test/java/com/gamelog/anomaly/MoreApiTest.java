package com.gamelog.anomaly;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gamelog.anomaly.dao.AnomalyDao;
import com.gamelog.anomaly.dao.GameServerDao;
import com.gamelog.anomaly.dao.LogEntryDao;
import com.gamelog.anomaly.dao.UserDao;
import com.gamelog.anomaly.domain.Anomaly;
import com.gamelog.anomaly.domain.GameServer;
import com.gamelog.anomaly.domain.LogEntry;
import com.gamelog.anomaly.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDateTime;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MoreApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserService userService;

    @Autowired
    private GameServerDao serverDao;

    @Autowired
    private LogEntryDao logEntryDao;

    @Autowired
    private AnomalyDao anomalyDao;

    @Autowired
    private UserDao userDao;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private String adminToken;
    private String viewerToken;

    @BeforeEach
    void setUp() throws Exception {
        jdbcTemplate.update("delete from anomalies");
        jdbcTemplate.update("delete from log_entries");
        jdbcTemplate.update("delete from anomaly_rules");
        jdbcTemplate.update("delete from game_servers");
        jdbcTemplate.update("delete from users");

        userService.createUser("admin", "admin123", "admin@test.com", "ADMIN");
        userService.createUser("viewer", "viewer123", "viewer@test.com", "VIEWER");

        adminToken = login("admin", "admin123");
        viewerToken = login("viewer", "viewer123");
    }

    @Test
    void adminCanCreateAndUpdateServer() throws Exception {
        MvcResult create = mockMvc.perform(post("/servers")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"测试服A","gameName":"王者荣耀","host":"10.0.0.10",
                                 "port":8001,"region":"华东","status":"ONLINE"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("测试服A"))
                .andReturn();

        long id = objectMapper.readTree(create.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        mockMvc.perform(put("/servers/" + id)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"测试服B","gameName":"王者荣耀","host":"10.0.0.10",
                                 "port":8001,"region":"华北","status":"MAINTENANCE"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("测试服B"))
                .andExpect(jsonPath("$.data.status").value("MAINTENANCE"));
    }

    @Test
    void duplicateServerNameShouldReturnConflict() throws Exception {
        String body = """
                {"name":"重复服","gameName":"英雄联盟","host":"10.0.0.20",
                 "port":7001,"region":"华东","status":"ONLINE"}
                """;
        mockMvc.perform(post("/servers")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk());

        mockMvc.perform(post("/servers")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(409));
    }

    @Test
    void serverDeleteWithLogsShouldReturnConflict() throws Exception {
        GameServer server = createServer("有日志的服");
        insertLog(server.getId(), "ERROR", "测试错误日志");

        mockMvc.perform(delete("/servers/" + server.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(409));
    }

    @Test
    void ruleCrudShouldWork() throws Exception {
        MvcResult create = mockMvc.perform(post("/rules")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"测试规则","ruleType":"ERROR_COUNT","levelFilter":"ERROR",
                                 "threshold":5,"windowSeconds":300,"severity":"WARNING","enabled":true}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("测试规则"))
                .andReturn();

        long id = objectMapper.readTree(create.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        mockMvc.perform(put("/rules/" + id)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"测试规则","ruleType":"ERROR_COUNT","levelFilter":"ERROR",
                                 "threshold":10,"windowSeconds":300,"severity":"WARNING","enabled":true}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.threshold").value(10));

        mockMvc.perform(get("/rules").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));

        mockMvc.perform(delete("/rules/" + id).header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/rules").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));
    }

    @Test
    void keywordRuleWithoutKeywordShouldReturnBadRequest() throws Exception {
        mockMvc.perform(post("/rules")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"空关键字规则","ruleType":"KEYWORD","threshold":1,
                                 "windowSeconds":300,"severity":"WARNING","enabled":true}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    void batchIngestShouldWork() throws Exception {
        GameServer server = createServer("批量日志服");

        mockMvc.perform(post("/logs/batch")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"logs":[
                                  {"serverId":%d,"level":"INFO","message":"玩家登录成功"},
                                  {"serverId":%d,"level":"ERROR","message":"连接超时 timeout"}
                                ]}
                                """.formatted(server.getId(), server.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.received").value(2));

        mockMvc.perform(get("/logs").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(2));
    }

    @Test
    void dashboardSummaryAndTrendShouldWork() throws Exception {
        GameServer server = createServer("看板服");
        insertLog(server.getId(), "ERROR", "看板错误日志");
        insertLog(server.getId(), "INFO", "看板正常日志");

        mockMvc.perform(get("/dashboard/summary").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.serverTotal").value(1))
                .andExpect(jsonPath("$.data.logTotal").value(2))
                .andExpect(jsonPath("$.data.openAnomalies").value(0));

        mockMvc.perform(get("/dashboard/trend").param("hours", "2")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2));
    }

    @Test
    void dashboardLevelDistributionAndTopServersShouldWork() throws Exception {
        GameServer server = createServer("统计服");
        insertLog(server.getId(), "ERROR", "错误1");
        insertLog(server.getId(), "ERROR", "错误2");
        insertLog(server.getId(), "INFO", "正常1");

        mockMvc.perform(get("/dashboard/level-distribution").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2));

        mockMvc.perform(get("/dashboard/top-servers").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].serverName").value("统计服"))
                .andExpect(jsonPath("$.data[0].total").value(3))
                .andExpect(jsonPath("$.data[0].errors").value(2));
    }

    @Test
    void anomalyStatsShouldWork() throws Exception {
        GameServer server = createServer("异常统计服");
        insertAnomaly(server, "OPEN", "CRITICAL");
        insertAnomaly(server, "RESOLVED", "WARNING");

        mockMvc.perform(get("/anomalies/stats").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(2))
                .andExpect(jsonPath("$.data.open").value(1))
                .andExpect(jsonPath("$.data.resolved").value(1))
                .andExpect(jsonPath("$.data.critical").value(1));
    }

    @Test
    void viewerCannotCreateRule() throws Exception {
        mockMvc.perform(post("/rules")
                        .header("Authorization", "Bearer " + viewerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"观察员不能建规则","ruleType":"ERROR_COUNT","levelFilter":"ERROR",
                                 "threshold":5,"windowSeconds":300,"severity":"WARNING","enabled":true}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
    }

    @Test
    void adminCanChangeUserRole() throws Exception {
        Long viewerId = userDao.findByUsername("viewer").getId();

        mockMvc.perform(patch("/users/" + viewerId + "/role")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"ANALYST\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value("viewer"))
                .andExpect(jsonPath("$.data.role").value("ANALYST"));

        mockMvc.perform(get("/users").header("Authorization", "Bearer " + viewerToken))
                .andExpect(status().isForbidden());
    }

    private GameServer createServer(String name) {
        GameServer server = new GameServer();
        server.setName(name);
        server.setGameName("英雄联盟");
        server.setHost("10.0.0.30");
        server.setPort(7001);
        server.setRegion("华东");
        server.setStatus("ONLINE");
        server.setId(serverDao.insert(server));
        return server;
    }

    private void insertLog(Long serverId, String level, String message) {
        LogEntry log = new LogEntry();
        log.setServerId(serverId);
        log.setLogTime(LocalDateTime.now().minusMinutes(1));
        log.setLevel(level);
        log.setLogger("GameServer");
        log.setMessage(message);
        logEntryDao.insert(log);
    }

    private void insertAnomaly(GameServer server, String status, String severity) {
        Anomaly anomaly = new Anomaly();
        anomaly.setServerId(server.getId());
        anomaly.setRuleName("测试规则");
        anomaly.setType("ERROR_COUNT");
        anomaly.setSeverity(severity);
        anomaly.setTitle(server.getName() + " · 测试异常");
        anomaly.setDescription("测试异常记录");
        anomaly.setMetricValue(10);
        anomaly.setThreshold(5);
        anomaly.setStatus(status);
        anomaly.setDetectedAt(LocalDateTime.now().minusMinutes(1));
        anomalyDao.insert(anomaly);
    }

    private String login(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        return body.path("data").path("token").asText();
    }
}
