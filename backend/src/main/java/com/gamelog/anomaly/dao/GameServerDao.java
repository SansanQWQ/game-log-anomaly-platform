package com.gamelog.anomaly.dao;

import com.gamelog.anomaly.domain.GameServer;

import java.util.List;

public interface GameServerDao {

    List<GameServer> findAll(String keyword, String status);

    GameServer findById(Long id);

    Long insert(GameServer server);

    int update(GameServer server);

    int delete(Long id);

    int updateStatus(Long id, String status);

    long countAll();

    long countByStatus(String status);

    boolean existsById(Long id);

    boolean existsByName(String name);
}
