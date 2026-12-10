package com.gamelog.anomaly.controller;

import com.gamelog.anomaly.common.ApiResponse;
import com.gamelog.anomaly.domain.GameServer;
import com.gamelog.anomaly.dto.ManageDtos.ServerRequest;
import com.gamelog.anomaly.service.GameServerService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/servers")
public class ServerController {

    private final GameServerService serverService;

    public ServerController(GameServerService serverService) {
        this.serverService = serverService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('server:read')")
    public ApiResponse<List<GameServer>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status) {
        return ApiResponse.ok(serverService.list(keyword, status));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('server:read')")
    public ApiResponse<GameServer> get(@PathVariable Long id) {
        return ApiResponse.ok(serverService.get(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('server:write')")
    public ApiResponse<GameServer> create(@Valid @RequestBody ServerRequest request) {
        return ApiResponse.ok(serverService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('server:write')")
    public ApiResponse<GameServer> update(@PathVariable Long id,
                                          @Valid @RequestBody ServerRequest request) {
        return ApiResponse.ok(serverService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('server:write')")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        serverService.delete(id);
        return ApiResponse.ok();
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('server:write')")
    public ApiResponse<GameServer> updateStatus(@PathVariable Long id,
                                                @RequestParam String status) {
        return ApiResponse.ok(serverService.updateStatus(id, status));
    }
}
