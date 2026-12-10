package com.gamelog.anomaly.dao;

import com.gamelog.anomaly.domain.LogEntry;
import com.gamelog.anomaly.dto.DashboardDtos.LevelCount;
import com.gamelog.anomaly.dto.DashboardDtos.ServerStat;
import com.gamelog.anomaly.dto.LogDtos.LogQuery;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Repository
public class LogEntryDaoImpl implements LogEntryDao {

    private static final String BASE_SELECT =
            "select l.id, l.server_id, l.log_time, l.log_level, l.logger, l.message, "
                    + "l.trace_id, l.player_id, l.created_at, s.name as server_name "
                    + "from log_entries l left join game_servers s on l.server_id = s.id";

    private static final RowMapper<LogEntry> ROW_MAPPER = (rs, rowNum) -> {
        LogEntry log = new LogEntry();
        log.setId(rs.getLong("id"));
        log.setServerId(rs.getLong("server_id"));
        log.setServerName(rs.getString("server_name"));
        log.setLogTime(JdbcSupport.time(rs, "log_time"));
        log.setLevel(rs.getString("log_level"));
        log.setLogger(rs.getString("logger"));
        log.setMessage(rs.getString("message"));
        log.setTraceId(rs.getString("trace_id"));
        log.setPlayerId(rs.getString("player_id"));
        log.setCreatedAt(JdbcSupport.time(rs, "created_at"));
        return log;
    };

    private final JdbcTemplate jdbcTemplate;

    public LogEntryDaoImpl(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Long insert(LogEntry log) {
        String sql = "insert into log_entries(server_id, log_time, log_level, logger, message, "
                + "trace_id, player_id) values(?,?,?,?,?,?,?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, new String[]{"id"});
            ps.setLong(1, log.getServerId());
            ps.setTimestamp(2, Timestamp.valueOf(log.getLogTime()));
            ps.setString(3, log.getLevel());
            ps.setString(4, log.getLogger());
            ps.setString(5, log.getMessage());
            ps.setString(6, log.getTraceId());
            ps.setString(7, log.getPlayerId());
            return ps;
        }, keyHolder);
        Number key = keyHolder.getKey();
        return key == null ? null : key.longValue();
    }

    @Override
    public int batchInsert(List<LogEntry> logs) {
        if (logs == null || logs.isEmpty()) {
            return 0;
        }
        String sql = "insert into log_entries(server_id, log_time, log_level, logger, message, "
                + "trace_id, player_id) values(?,?,?,?,?,?,?)";
        jdbcTemplate.batchUpdate(sql, logs, 200, (ps, log) -> {
            ps.setLong(1, log.getServerId());
            ps.setTimestamp(2, Timestamp.valueOf(log.getLogTime()));
            ps.setString(3, log.getLevel());
            ps.setString(4, log.getLogger());
            ps.setString(5, log.getMessage());
            ps.setString(6, log.getTraceId());
            ps.setString(7, log.getPlayerId());
        });
        return logs.size();
    }

    @Override
    public List<LogEntry> find(LogQuery query) {
        List<Object> params = new ArrayList<>();
        String sql = BASE_SELECT + buildWhere(query, params)
                + " order by l.log_time desc, l.id desc limit ? offset ?";
        params.add(query.size());
        params.add(query.offset());
        return jdbcTemplate.query(sql, ROW_MAPPER, params.toArray());
    }

    @Override
    public long count(LogQuery query) {
        List<Object> params = new ArrayList<>();
        String sql = "select count(*) from log_entries l" + buildWhere(query, params);
        Long count = jdbcTemplate.queryForObject(sql, Long.class, params.toArray());
        return count == null ? 0 : count;
    }

    private String buildWhere(LogQuery query, List<Object> params) {
        StringBuilder sql = new StringBuilder(" where 1=1");
        if (query.serverId() != null) {
            sql.append(" and l.server_id = ?");
            params.add(query.serverId());
        }
        if (query.level() != null && !query.level().isBlank()) {
            sql.append(" and l.log_level = ?");
            params.add(query.level().trim().toUpperCase());
        }
        if (query.keyword() != null && !query.keyword().isBlank()) {
            sql.append(" and (l.message like ? or l.logger like ? or l.trace_id like ?)");
            String pattern = "%" + query.keyword().trim() + "%";
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
        }
        if (query.startTime() != null) {
            sql.append(" and l.log_time >= ?");
            params.add(Timestamp.valueOf(query.startTime()));
        }
        if (query.endTime() != null) {
            sql.append(" and l.log_time <= ?");
            params.add(Timestamp.valueOf(query.endTime()));
        }
        return sql.toString();
    }

    @Override
    public LogEntry findById(Long id) {
        List<LogEntry> logs = jdbcTemplate.query(
                BASE_SELECT + " where l.id = ?", ROW_MAPPER, id);
        return logs.isEmpty() ? null : logs.get(0);
    }

    @Override
    public int deleteById(Long id) {
        return jdbcTemplate.update("delete from log_entries where id = ?", id);
    }

    @Override
    public int deleteAll() {
        return jdbcTemplate.update("delete from log_entries");
    }

    @Override
    public long countAll() {
        Long count = jdbcTemplate.queryForObject("select count(*) from log_entries", Long.class);
        return count == null ? 0 : count;
    }

    @Override
    public long countSince(LocalDateTime since) {
        Long count = jdbcTemplate.queryForObject(
                "select count(*) from log_entries where log_time >= ?",
                Long.class, Timestamp.valueOf(since));
        return count == null ? 0 : count;
    }

    @Override
    public long countErrorsSince(LocalDateTime since) {
        Long count = jdbcTemplate.queryForObject(
                "select count(*) from log_entries where log_time >= ? "
                        + "and log_level in ('ERROR','FATAL')",
                Long.class, Timestamp.valueOf(since));
        return count == null ? 0 : count;
    }

    @Override
    public long countErrors(Long serverId, String levelFilter, LocalDateTime since) {
        if (levelFilter != null && !levelFilter.isBlank()) {
            Long count = jdbcTemplate.queryForObject(
                    "select count(*) from log_entries where server_id = ? and log_time >= ? "
                            + "and log_level = ?",
                    Long.class, serverId, Timestamp.valueOf(since), levelFilter.toUpperCase());
            return count == null ? 0 : count;
        }
        Long count = jdbcTemplate.queryForObject(
                "select count(*) from log_entries where server_id = ? and log_time >= ? "
                        + "and log_level in ('ERROR','FATAL')",
                Long.class, serverId, Timestamp.valueOf(since));
        return count == null ? 0 : count;
    }

    @Override
    public long countKeyword(Long serverId, String keyword, LocalDateTime since) {
        Long count = jdbcTemplate.queryForObject(
                "select count(*) from log_entries where server_id = ? and log_time >= ? "
                        + "and message like ?",
                Long.class, serverId, Timestamp.valueOf(since), "%" + keyword + "%");
        return count == null ? 0 : count;
    }

    @Override
    public long countByServerSince(Long serverId, LocalDateTime since) {
        Long count = jdbcTemplate.queryForObject(
                "select count(*) from log_entries where server_id = ? and log_time >= ?",
                Long.class, serverId, Timestamp.valueOf(since));
        return count == null ? 0 : count;
    }

    @Override
    public long countByServer(Long serverId) {
        Long count = jdbcTemplate.queryForObject(
                "select count(*) from log_entries where server_id = ?", Long.class, serverId);
        return count == null ? 0 : count;
    }

    @Override
    public List<TimeLevel> findTimeLevelSince(LocalDateTime since) {
        return jdbcTemplate.query(
                "select log_time, log_level from log_entries where log_time >= ? order by log_time asc",
                (rs, rowNum) -> new TimeLevel(
                        JdbcSupport.time(rs, "log_time"), rs.getString("log_level")),
                Timestamp.valueOf(since));
    }

    @Override
    public List<LevelCount> countByLevel(LocalDateTime since) {
        return jdbcTemplate.query(
                "select log_level, count(*) as cnt from log_entries where log_time >= ? "
                        + "group by log_level order by cnt desc",
                (rs, rowNum) -> new LevelCount(rs.getString("log_level"), rs.getLong("cnt")),
                Timestamp.valueOf(since));
    }

    @Override
    public List<ServerStat> countByServer(LocalDateTime since, int limit) {
        String sql = "select l.server_id, s.name as server_name, count(*) as total, "
                + "sum(case when l.log_level in ('ERROR','FATAL') then 1 else 0 end) as errors "
                + "from log_entries l left join game_servers s on l.server_id = s.id "
                + "where l.log_time >= ? group by l.server_id, s.name "
                + "order by total desc limit ?";
        return jdbcTemplate.query(sql, (rs, rowNum) -> new ServerStat(
                        rs.getLong("server_id"),
                        rs.getString("server_name"),
                        rs.getLong("total"),
                        rs.getLong("errors")),
                Timestamp.valueOf(since), limit);
    }
}
