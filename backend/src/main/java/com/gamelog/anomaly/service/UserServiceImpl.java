package com.gamelog.anomaly.service;

import com.gamelog.anomaly.common.BusinessException;
import com.gamelog.anomaly.config.RolePermissions;
import com.gamelog.anomaly.dao.UserDao;
import com.gamelog.anomaly.domain.User;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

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

    @Override
    public List<User> listUsers() {
        return userDao.findAll();
    }

    @Override
    @Transactional
    public User updateRole(Long id, String role) {
        User user = userDao.findById(id);
        if (user == null) {
            throw BusinessException.notFound("用户");
        }
        String normalized = role == null ? "" : role.trim().toUpperCase();
        if (!RolePermissions.isValid(normalized)) {
            throw new BusinessException(400, "角色只能是 ADMIN、ANALYST 或 VIEWER");
        }
        if (RolePermissions.ADMIN.equals(user.getRole())
                && !RolePermissions.ADMIN.equals(normalized)
                && userDao.countByRole(RolePermissions.ADMIN) <= 1) {
            throw new BusinessException(400, "系统至少需要一个管理员");
        }
        userDao.updateRole(id, normalized);
        user.setRole(normalized);
        return user;
    }
}
