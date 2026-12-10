package com.gamelog.anomaly.dao;

import com.gamelog.anomaly.domain.GameServer;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.util.ArrayList;
import java.util.List;

@Repository
public class GameServerDaoImpl implements GameServerDao {

    private static final RowMapper<GameServer> ROW_MAPPER = (rs, rowNum) -> {
        GameServer server = new GameServer();
        server.setId(rs.getLong("id"));
        server.setName(rs.getString("name"));
        server.setGameName(rs.getString("game_name"));
        server.setHost(rs.getString("host"));
        server.setPort(rs.getInt("port"));
        server.setRegion(rs.getString("region"));
        server.setStatus(rs.getString("status"));
        server.setDescription(rs.getString("description"));
        server.setCreatedAt(JdbcSupport.time(rs, "created_at"));
        return server;
    };

    private final JdbcTemplate jdbcTemplate;

    public GameServerDaoImpl(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public List<GameServer> findAll(String keyword, String status) {
        StringBuilder sql = new StringBuilder("select * from game_servers where 1=1");
        List<Object> params = new ArrayList<>();
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" and (name like ? or game_name like ? or host like ?)");
            String pattern = "%" + keyword.trim() + "%";
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
        }
        if (status != null && !status.isBlank()) {
            sql.append(" and status = ?");
            params.add(status);
        }
        sql.append(" order by id asc");
        return jdbcTemplate.query(sql.toString(), ROW_MAPPER, params.toArray());
    }

    @Override
    public GameServer findById(Long id) {
        List<GameServer> servers = jdbcTemplate.query(
                "select * from game_servers where id = ?", ROW_MAPPER, id);
        return servers.isEmpty() ? null : servers.get(0);
    }

    @Override
    public Long insert(GameServer server) {
        String sql = "insert into game_servers(name, game_name, host, port, region, status, description) "
                + "values(?,?,?,?,?,?,?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, new String[]{"id"});
            ps.setString(1, server.getName());
            ps.setString(2, server.getGameName());
            ps.setString(3, server.getHost());
            ps.setInt(4, server.getPort());
            ps.setString(5, server.getRegion());
            ps.setString(6, server.getStatus());
            ps.setString(7, server.getDescription());
            return ps;
        }, keyHolder);
        Number key = keyHolder.getKey();
        return key == null ? null : key.longValue();
    }

    @Override
    public int update(GameServer server) {
        String sql = "update game_servers set name=?, game_name=?, host=?, port=?, region=?, "
                + "status=?, description=? where id=?";
        return jdbcTemplate.update(sql,
                server.getName(), server.getGameName(), server.getHost(), server.getPort(),
                server.getRegion(), server.getStatus(), server.getDescription(), server.getId());
    }

    @Override
    public int delete(Long id) {
        return jdbcTemplate.update("delete from game_servers where id = ?", id);
    }

    @Override
    public int updateStatus(Long id, String status) {
        return jdbcTemplate.update("update game_servers set status = ? where id = ?", status, id);
    }

    @Override
    public long countAll() {
        Long count = jdbcTemplate.queryForObject("select count(*) from game_servers", Long.class);
        return count == null ? 0 : count;
    }

    @Override
    public long countByStatus(String status) {
        Long count = jdbcTemplate.queryForObject(
                "select count(*) from game_servers where status = ?", Long.class, status);
        return count == null ? 0 : count;
    }

    @Override
    public boolean existsById(Long id) {
        Long count = jdbcTemplate.queryForObject(
                "select count(*) from game_servers where id = ?", Long.class, id);
        return count != null && count > 0;
    }

    @Override
    public boolean existsByName(String name) {
        Long count = jdbcTemplate.queryForObject(
                "select count(*) from game_servers where name = ?", Long.class, name);
        return count != null && count > 0;
    }
}
