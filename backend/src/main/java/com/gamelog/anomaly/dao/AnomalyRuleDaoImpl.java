package com.gamelog.anomaly.dao;

import com.gamelog.anomaly.domain.AnomalyRule;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

@Repository
public class AnomalyRuleDaoImpl implements AnomalyRuleDao {

    private static final RowMapper<AnomalyRule> ROW_MAPPER = (rs, rowNum) -> {
        AnomalyRule rule = new AnomalyRule();
        rule.setId(rs.getLong("id"));
        rule.setName(rs.getString("name"));
        rule.setRuleType(rs.getString("rule_type"));
        rule.setLevelFilter(rs.getString("level_filter"));
        rule.setKeyword(rs.getString("keyword"));
        rule.setThreshold(rs.getInt("threshold"));
        rule.setWindowSeconds(rs.getInt("window_seconds"));
        rule.setSeverity(rs.getString("severity"));
        rule.setEnabled(rs.getBoolean("enabled"));
        rule.setDescription(rs.getString("description"));
        rule.setCreatedAt(JdbcSupport.time(rs, "created_at"));
        return rule;
    };

    private final JdbcTemplate jdbcTemplate;

    public AnomalyRuleDaoImpl(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public List<AnomalyRule> findAll(Boolean enabled) {
        StringBuilder sql = new StringBuilder("select * from anomaly_rules where 1=1");
        List<Object> params = new ArrayList<>();
        if (enabled != null) {
            sql.append(" and enabled = ?");
            params.add(enabled);
        }
        sql.append(" order by id asc");
        return jdbcTemplate.query(sql.toString(), ROW_MAPPER, params.toArray());
    }

    @Override
    public AnomalyRule findById(Long id) {
        List<AnomalyRule> rules = jdbcTemplate.query(
                "select * from anomaly_rules where id = ?", ROW_MAPPER, id);
        return rules.isEmpty() ? null : rules.get(0);
    }

    @Override
    public Long insert(AnomalyRule rule) {
        String sql = "insert into anomaly_rules(name, rule_type, level_filter, keyword, threshold, "
                + "window_seconds, severity, enabled, description) values(?,?,?,?,?,?,?,?,?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, new String[]{"id"});
            ps.setString(1, rule.getName());
            ps.setString(2, rule.getRuleType());
            setNullableString(ps, 3, rule.getLevelFilter());
            setNullableString(ps, 4, rule.getKeyword());
            ps.setInt(5, rule.getThreshold());
            ps.setInt(6, rule.getWindowSeconds());
            ps.setString(7, rule.getSeverity());
            ps.setBoolean(8, Boolean.TRUE.equals(rule.getEnabled()));
            setNullableString(ps, 9, rule.getDescription());
            return ps;
        }, keyHolder);
        Number key = keyHolder.getKey();
        return key == null ? null : key.longValue();
    }

    @Override
    public int update(AnomalyRule rule) {
        String sql = "update anomaly_rules set name=?, rule_type=?, level_filter=?, keyword=?, "
                + "threshold=?, window_seconds=?, severity=?, enabled=?, description=? where id=?";
        return jdbcTemplate.update(sql,
                rule.getName(), rule.getRuleType(), rule.getLevelFilter(), rule.getKeyword(),
                rule.getThreshold(), rule.getWindowSeconds(), rule.getSeverity(),
                Boolean.TRUE.equals(rule.getEnabled()), rule.getDescription(), rule.getId());
    }

    @Override
    public int delete(Long id) {
        return jdbcTemplate.update("delete from anomaly_rules where id = ?", id);
    }

    @Override
    public long count() {
        Long count = jdbcTemplate.queryForObject("select count(*) from anomaly_rules", Long.class);
        return count == null ? 0 : count;
    }

    @Override
    public boolean existsByName(String name) {
        Long count = jdbcTemplate.queryForObject(
                "select count(*) from anomaly_rules where name = ?", Long.class, name);
        return count != null && count > 0;
    }

    private void setNullableString(PreparedStatement ps, int index, String value)
            throws java.sql.SQLException {
        if (value == null || value.isBlank()) {
            ps.setNull(index, Types.VARCHAR);
        } else {
            ps.setString(index, value);
        }
    }
}
