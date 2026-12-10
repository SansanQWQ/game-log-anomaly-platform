package com.gamelog.anomaly;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gamelog.anomaly.dao.GameServerDao;
import com.gamelog.anomaly.dao.LogEntryDao;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LogApiTest {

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
    private JdbcTemplate jdbcTemplate;

    private Long serverId;
    private String token;

    @BeforeEach
    void setUp() throws Exception {
        jdbcTemplate.update("delete from anomalies");
        jdbcTemplate.update("delete from log_entries");
        jdbcTemplate.update("delete from anomaly_rules");
        jdbcTemplate.update("delete from game_servers");
        jdbcTemplate.update("delete from users");

        userService.createUser("admin", "admin123", null, "ADMIN");
        token = login();

        GameServer server = new GameServer();
        server.setName("日志测试服");
        server.setGameName("王者荣耀");
        server.setHost("10.0.0.2");
        server.setPort(8001);
        server.setRegion("华南");
        server.setStatus("ONLINE");
        serverId = serverDao.insert(server);

        for (int i = 0; i < 3; i++) {
            insert("ERROR", "匹配服务异常 index=" + i);
        }
        for (int i = 0; i < 2; i++) {
            insert("INFO", "玩家登录成功 index=" + i);
        }
    }

    @Test
    void shouldFilterByLevelAndPaginate() throws Exception {
        mockMvc.perform(get("/logs")
                        .header("Authorization", "Bearer " + token)
                        .param("level", "ERROR")
                        .param("page", "1")
                        .param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.total").value(3))
                .andExpect(jsonPath("$.data.list.length()").value(2))
                .andExpect(jsonPath("$.data.list[0].level").value("ERROR"))
                .andExpect(jsonPath("$.data.list[0].serverName").value("日志测试服"));

        mockMvc.perform(get("/logs")
                        .header("Authorization", "Bearer " + token)
                        .param("level", "ERROR")
                        .param("page", "2")
                        .param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.list.length()").value(1))
                .andExpect(jsonPath("$.data.totalPages").value(2));
    }

    @Test
    void shouldIngestLogAndNormalizeLevel() throws Exception {
        mockMvc.perform(post("/logs")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"serverId":%d,"level":"warn","logger":"NetworkMonitor",
                                 "message":"网络抖动 latency=320ms","playerId":"P100001"}
                                """.formatted(serverId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.level").value("WARN"))
                .andExpect(jsonPath("$.data.serverName").value("日志测试服"));
    }

    @Test
    void shouldRejectInvalidLevel() throws Exception {
        mockMvc.perform(post("/logs")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"serverId":%d,"level":"TRACE","message":"bad level"}
                                """.formatted(serverId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
    }

    private void insert(String level, String message) {
        LogEntry log = new LogEntry();
        log.setServerId(serverId);
        log.setLogTime(LocalDateTime.now().minusMinutes(1));
        log.setLevel(level);
        log.setLogger("GameServer");
        log.setMessage(message);
        logEntryDao.insert(log);
    }

    private String login() throws Exception {
        MvcResult result = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"admin","password":"admin123"}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        return body.path("data").path("token").asText();
    }
}
