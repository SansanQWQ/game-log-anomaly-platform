package com.gamelog.anomaly.service;

import com.gamelog.anomaly.common.BusinessException;
import com.gamelog.anomaly.config.RolePermissions;
import com.gamelog.anomaly.dao.UserDao;
import com.gamelog.anomaly.domain.User;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserServiceImpl implements UserService {

    private final UserDao userDao;
    private final PasswordEncoder passwordEncoder;

    public UserServiceImpl(UserDao userDao, PasswordEncoder passwordEncoder) {
        this.userDao = userDao;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public User findByUsername(String username) {
        return userDao.findByUsername(username);
    }

    @Override
    @Transactional
    public User createUser(String username, String rawPassword, String email, String role) {
        if (userDao.findByUsername(username) != null) {
            throw BusinessException.conflict("用户名已存在");
        }
        String normalizedRole = RolePermissions.isValid(role) ? role : RolePermissions.ANALYST;

        User user = new User();
        user.setUsername(username.trim());
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setEmail(email);
        user.setRole(normalizedRole);
        userDao.save(user);
        return user;
    }

    @Override
    public boolean existsByUsername(String username) {
        return userDao.findByUsername(username) != null;
    }
}
