package com.gamelog.anomaly.dao;

import com.gamelog.anomaly.domain.User;

import java.util.List;

public interface UserDao {

    int save(User user);

    User findByUsername(String username);

    User findById(Long id);

    List<User> findAll();

    int updateRole(Long id, String role);

    long count();

    long countByRole(String role);
}
