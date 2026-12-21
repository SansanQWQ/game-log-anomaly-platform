package com.gamelog.anomaly.controller;

import com.gamelog.anomaly.common.ApiResponse;
import com.gamelog.anomaly.domain.User;
import com.gamelog.anomaly.dto.AuthDtos.UserView;
import com.gamelog.anomaly.dto.UserDtos.UpdateRoleRequest;
import com.gamelog.anomaly.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('user:manage')")
    public ApiResponse<List<UserView>> list() {
        List<UserView> users = userService.listUsers().stream()
                .map(this::toView)
                .toList();
        return ApiResponse.ok(users);
    }

    @PatchMapping("/{id}/role")
    @PreAuthorize("hasAuthority('user:manage')")
    public ApiResponse<UserView> updateRole(@PathVariable Long id,
                                            @Valid @RequestBody UpdateRoleRequest request) {
        return ApiResponse.ok(toView(userService.updateRole(id, request.role())));
    }

    private UserView toView(User user) {
        return new UserView(user.getId(), user.getUsername(), user.getEmail(), user.getRole());
    }
}
