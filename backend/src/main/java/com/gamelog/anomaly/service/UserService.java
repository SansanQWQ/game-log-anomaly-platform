package com.gamelog.anomaly.service;

import com.gamelog.anomaly.domain.User;

import java.util.List;

public interface UserService {

    User findByUsername(String username);

    User createUser(String username, String rawPassword, String email, String role);

    boolean existsByUsername(String username);

    List<User> listUsers();

    User updateRole(Long id, String role);
}
