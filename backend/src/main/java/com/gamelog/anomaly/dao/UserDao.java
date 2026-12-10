package com.gamelog.anomaly.dao;

import com.gamelog.anomaly.domain.User;

public interface UserDao {

    int save(User user);

    User findByUsername(String username);

    User findById(Long id);

    long count();
}
