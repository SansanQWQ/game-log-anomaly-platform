package com.gamelog.anomaly.dao;

import com.gamelog.anomaly.domain.Anomaly;
import com.gamelog.anomaly.dto.AnomalyDtos.AnomalyQuery;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Repository
public class AnomalyDaoImpl implements AnomalyDao {

    private static final String BASE_SELECT =
            "select a.id, a.server_id, a.rule_id, a.rule_name, a.anomaly_type, a.severity, "
                    + "a.title, a.description, a.metric_value, a.threshold, a.status, "
                    + "a.detected_at, a.handled_at, a.handled_by, s.name as server_name "
                    + "from anomalies a left join game_servers s on a.server_id = s.id";

    private static final RowMapper<Anomaly> ROW_MAPPER = (rs, rowNum) -> {
        Anomaly anomaly = new Anomaly();
        anomaly.setId(rs.getLong("id"));
        anomaly.setServerId(rs.getLong("server_id"));
        anomaly.setServerName(rs.getString("server_name"));
        long ruleId = rs.getLong("rule_id");
        anomaly.setRuleId(rs.wasNull() ? null : ruleId);
        anomaly.setRuleName(rs.getString("rule_name"));
        anomaly.setType(rs.getString("anomaly_type"));
        anomaly.setSeverity(rs.getString("severity"));
        anomaly.setTitle(rs.getString("title"));
        anomaly.setDescription(rs.getString("description"));
        anomaly.setMetricValue(rs.getInt("metric_value"));
        anomaly.setThreshold(rs.getInt("threshold"));
        anomaly.setStatus(rs.getString("status"));
        anomaly.setDetectedAt(JdbcSupport.time(rs, "detected_at"));
        anomaly.setHandledAt(JdbcSupport.time(rs, "handled_at"));
        anomaly.setHandledBy(rs.getString("handled_by"));
        return anomaly;
    };

    private final JdbcTemplate jdbcTemplate;

    public AnomalyDaoImpl(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Long insert(Anomaly anomaly) {
        String sql = "insert into anomalies(server_id, rule_id, rule_name, anomaly_type, severity, "
                + "title, description, metric_value, threshold, status, detected_at) "
                + "values(?,?,?,?,?,?,?,?,?,?,?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, new String[]{"id"});
            ps.setLong(1, anomaly.getServerId());
            if (anomaly.getRuleId() == null) {
                ps.setNull(2, java.sql.Types.BIGINT);
            } else {
                ps.setLong(2, anomaly.getRuleId());
            }
            ps.setString(3, anomaly.getRuleName());
            ps.setString(4, anomaly.getType());
            ps.setString(5, anomaly.getSeverity());
            ps.setString(6, anomaly.getTitle());
            ps.setString(7, anomaly.getDescription());
            ps.setInt(8, anomaly.getMetricValue() == null ? 0 : anomaly.getMetricValue());
            ps.setInt(9, anomaly.getThreshold() == null ? 0 : anomaly.getThreshold());
            ps.setString(10, anomaly.getStatus());
            ps.setTimestamp(11, Timestamp.valueOf(anomaly.getDetectedAt()));
            return ps;
        }, keyHolder);
        Number key = keyHolder.getKey();
        return key == null ? null : key.longValue();
    }

    @Override
    public Anomaly findById(Long id) {
        List<Anomaly> anomalies = jdbcTemplate.query(
                BASE_SELECT + " where a.id = ?", ROW_MAPPER, id);
        return anomalies.isEmpty() ? null : anomalies.get(0);
    }

    @Override
    public List<Anomaly> findPage(AnomalyQuery query) {
        List<Object> params = new ArrayList<>();
        String sql = BASE_SELECT + buildWhere(query, params)
                + " order by a.detected_at desc, a.id desc limit ? offset ?";
        params.add(query.size());
        params.add(query.offset());
        return jdbcTemplate.query(sql, ROW_MAPPER, params.toArray());
    }

    @Override
    public long count(AnomalyQuery query) {
        List<Object> params = new ArrayList<>();
        String sql = "select count(*) from anomalies a" + buildWhere(query, params);
        Long count = jdbcTemplate.queryForObject(sql, Long.class, params.toArray());
        return count == null ? 0 : count;
    }

    private String buildWhere(AnomalyQuery query, List<Object> params) {
        StringBuilder sql = new StringBuilder(" where 1=1");
        if (query.status() != null && !query.status().isBlank()) {
            sql.append(" and a.status = ?");
            params.add(query.status().trim().toUpperCase());
        }
        if (query.severity() != null && !query.severity().isBlank()) {
            sql.append(" and a.severity = ?");
            params.add(query.severity().trim().toUpperCase());
        }
        if (query.serverId() != null) {
            sql.append(" and a.server_id = ?");
            params.add(query.serverId());
        }
        return sql.toString();
    }

    @Override
    public int updateStatus(Long id, String status, String handledBy) {
        return jdbcTemplate.update(
                "update anomalies set status = ?, handled_at = CURRENT_TIMESTAMP, handled_by = ? "
                        + "where id = ?",
                status, handledBy, id);
    }

    @Override
    public boolean existsActive(Long serverId, Long ruleId, LocalDateTime since) {
        Long count;
        if (ruleId == null) {
            count = jdbcTemplate.queryForObject(
                    "select count(*) from anomalies where server_id = ? and rule_id is null "
                            + "and status <> 'RESOLVED' and detected_at >= ?",
                    Long.class, serverId, Timestamp.valueOf(since));
        } else {
            count = jdbcTemplate.queryForObject(
                    "select count(*) from anomalies where server_id = ? and rule_id = ? "
                            + "and status <> 'RESOLVED' and detected_at >= ?",
                    Long.class, serverId, ruleId, Timestamp.valueOf(since));
        }
        return count != null && count > 0;
    }

    @Override
    public List<Anomaly> findRecent(int limit) {
        return jdbcTemplate.query(
                BASE_SELECT + " order by a.detected_at desc, a.id desc limit ?",
                ROW_MAPPER, limit);
    }

    @Override
    public long countAll() {
        Long count = jdbcTemplate.queryForObject("select count(*) from anomalies", Long.class);
        return count == null ? 0 : count;
    }

    @Override
    public long countOpen() {
        Long count = jdbcTemplate.queryForObject(
                "select count(*) from anomalies where status <> 'RESOLVED'", Long.class);
        return count == null ? 0 : count;
    }

    @Override
    public long countOpenBySeverity(String severity) {
        Long count = jdbcTemplate.queryForObject(
                "select count(*) from anomalies where status <> 'RESOLVED' and severity = ?",
                Long.class, severity);
        return count == null ? 0 : count;
    }

    @Override
    public long countSince(LocalDateTime since) {
        Long count = jdbcTemplate.queryForObject(
                "select count(*) from anomalies where detected_at >= ?",
                Long.class, Timestamp.valueOf(since));
        return count == null ? 0 : count;
    }

    @Override
    public Map<String, Long> countByStatus() {
        return jdbcTemplate.query(
                "select status, count(*) as cnt from anomalies group by status",
                rs -> {
                    Map<String, Long> result = new LinkedHashMap<>();
                    while (rs.next()) {
                        result.put(rs.getString("status"), rs.getLong("cnt"));
                    }
                    return result;
                });
    }

    @Override
    public int deleteAll() {
        return jdbcTemplate.update("delete from anomalies");
    }

    @Override
    public int deleteByServer(Long serverId) {
        return jdbcTemplate.update("delete from anomalies where server_id = ?", serverId);
    }
}
