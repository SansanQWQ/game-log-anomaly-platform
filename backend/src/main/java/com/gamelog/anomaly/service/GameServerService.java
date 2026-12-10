package com.gamelog.anomaly.service;

import com.gamelog.anomaly.common.BusinessException;
import com.gamelog.anomaly.dao.GameServerDao;
import com.gamelog.anomaly.dao.LogEntryDao;
import com.gamelog.anomaly.domain.GameServer;
import com.gamelog.anomaly.dto.ManageDtos.ServerRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
public class GameServerService {

    private static final Set<String> STATUSES = Set.of("ONLINE", "OFFLINE", "MAINTENANCE");

    private final GameServerDao serverDao;
    private final LogEntryDao logEntryDao;

    public GameServerService(GameServerDao serverDao, LogEntryDao logEntryDao) {
        this.serverDao = serverDao;
        this.logEntryDao = logEntryDao;
    }

    public List<GameServer> list(String keyword, String status) {
        return serverDao.findAll(keyword, status);
    }

    public GameServer get(Long id) {
        GameServer server = serverDao.findById(id);
        if (server == null) {
            throw BusinessException.notFound("服务器");
        }
        return server;
    }

    @Transactional
    public GameServer create(ServerRequest request) {
        if (serverDao.existsByName(request.name().trim())) {
            throw BusinessException.conflict("服务器名称已存在");
        }
        GameServer server = new GameServer();
        apply(server, request);
        Long id = serverDao.insert(server);
        server.setId(id);
        return server;
    }

    @Transactional
    public GameServer update(Long id, ServerRequest request) {
        GameServer server = get(id);
        GameServer sameName = serverDao.findAll(request.name().trim(), null).stream()
                .filter(item -> !item.getId().equals(id))
                .findFirst()
                .orElse(null);
        if (sameName != null) {
            throw BusinessException.conflict("服务器名称已存在");
        }
        apply(server, request);
        serverDao.update(server);
        return server;
    }

    @Transactional
    public void delete(Long id) {
        get(id);
        long logCount = logEntryDao.countByServer(id);
        if (logCount > 0) {
            throw BusinessException.conflict(
                    "该服务器下还有 " + logCount + " 条日志，请先清理日志后再删除");
        }
        serverDao.delete(id);
    }

    @Transactional
    public GameServer updateStatus(Long id, String status) {
        GameServer server = get(id);
        String normalized = status == null ? "" : status.trim().toUpperCase();
        if (!STATUSES.contains(normalized)) {
            throw new BusinessException(400, "服务器状态只能是 ONLINE、OFFLINE 或 MAINTENANCE");
        }
        serverDao.updateStatus(id, normalized);
        server.setStatus(normalized);
        return server;
    }

    private void apply(GameServer server, ServerRequest request) {
        String status = request.status() == null ? "ONLINE" : request.status().trim().toUpperCase();
        if (!STATUSES.contains(status)) {
            throw new BusinessException(400, "服务器状态只能是 ONLINE、OFFLINE 或 MAINTENANCE");
        }
        server.setName(request.name().trim());
        server.setGameName(request.gameName().trim());
        server.setHost(request.host().trim());
        server.setPort(request.port());
        server.setRegion(request.region());
        server.setStatus(status);
        server.setDescription(request.description());
    }
}
