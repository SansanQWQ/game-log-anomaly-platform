package com.gamelog.anomaly.dao;

import com.gamelog.anomaly.domain.User;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.util.List;

@Repository
public class UserDaoImpl implements UserDao {

    private static final RowMapper<User> ROW_MAPPER = (rs, rowNum) -> {
        User user = new User();
        user.setId(rs.getLong("id"));
        user.setUsername(rs.getString("username"));
        user.setPassword(rs.getString("password"));
        user.setEmail(rs.getString("email"));
        user.setRole(rs.getString("role"));
        user.setCreatedAt(JdbcSupport.time(rs, "created_at"));
        return user;
    };

    private final JdbcTemplate jdbcTemplate;

    public UserDaoImpl(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public int save(User user) {
        String sql = "insert into users(username, password, email, role) values(?,?,?,?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();
        int rows = jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, new String[]{"id"});
            ps.setString(1, user.getUsername());
            ps.setString(2, user.getPassword());
            ps.setString(3, user.getEmail());
            ps.setString(4, user.getRole());
            return ps;
        }, keyHolder);
        Number key = keyHolder.getKey();
        if (key != null) {
            user.setId(key.longValue());
        }
        return rows;
    }

    @Override
    public User findByUsername(String username) {
        List<User> users = jdbcTemplate.query(
                "select * from users where username = ?", ROW_MAPPER, username);
        return users.isEmpty() ? null : users.get(0);
    }

    @Override
    public User findById(Long id) {
        List<User> users = jdbcTemplate.query(
                "select * from users where id = ?", ROW_MAPPER, id);
        return users.isEmpty() ? null : users.get(0);
    }

    @Override
    public List<User> findAll() {
        return jdbcTemplate.query("select * from users order by id", ROW_MAPPER);
    }

    @Override
    public int updateRole(Long id, String role) {
        return jdbcTemplate.update("update users set role = ? where id = ?", role, id);
    }

    @Override
    public long count() {
        Long count = jdbcTemplate.queryForObject("select count(*) from users", Long.class);
        return count == null ? 0 : count;
    }

    @Override
    public long countByRole(String role) {
        Long count = jdbcTemplate.queryForObject(
                "select count(*) from users where role = ?", Long.class, role);
        return count == null ? 0 : count;
    }
}
