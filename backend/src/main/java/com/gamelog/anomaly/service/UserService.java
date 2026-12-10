package com.gamelog.anomaly.service;

import com.gamelog.anomaly.domain.User;

public interface UserService {

    User findByUsername(String username);

    User createUser(String username, String rawPassword, String email, String role);

    boolean existsByUsername(String username);
}
