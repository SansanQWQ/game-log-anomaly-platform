package com.gamelog.anomaly.service;

import com.gamelog.anomaly.common.BusinessException;
import com.gamelog.anomaly.common.CurrentUser;
import com.gamelog.anomaly.config.RolePermissions;
import com.gamelog.anomaly.domain.User;
import com.gamelog.anomaly.dto.AuthDtos.AuthResponse;
import com.gamelog.anomaly.dto.AuthDtos.LoginRequest;
import com.gamelog.anomaly.dto.AuthDtos.RegisterRequest;
import com.gamelog.anomaly.dto.AuthDtos.UserView;
import com.gamelog.anomaly.util.JwtUtil;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;

/**
 * 注册、登录、当前用户。
 */
@Service
public class AuthService {

    private final UserService userService;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;

    public AuthService(UserService userService,
                       AuthenticationManager authenticationManager,
                       JwtUtil jwtUtil) {
        this.userService = userService;
        this.authenticationManager = authenticationManager;
        this.jwtUtil = jwtUtil;
    }

    public UserView register(RegisterRequest request) {
        User user = userService.createUser(
                request.username(), request.password(), request.email(), RolePermissions.ANALYST);
        return toView(user);
    }

    public AuthResponse login(LoginRequest request) {
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            request.username(), request.password()));
        } catch (AuthenticationException e) {
            throw new BusinessException(401, "用户名或密码错误");
        }

        User user = userService.findByUsername(request.username());
        if (user == null) {
            throw new BusinessException(401, "用户名或密码错误");
        }
        String token = jwtUtil.generateToken(user.getUsername(), user.getRole());
        return new AuthResponse(token, "Bearer", jwtUtil.getExpirationMs(), toView(user));
    }

    public UserView current() {
        String username = CurrentUser.username();
        if (username == null) {
            throw new BusinessException(401, "未认证，请先登录");
        }
        User user = userService.findByUsername(username);
        if (user == null) {
            throw new BusinessException(401, "用户不存在");
        }
        return toView(user);
    }

    public UserView toView(User user) {
        return new UserView(user.getId(), user.getUsername(), user.getEmail(), user.getRole());
    }
}
