package com.gamelog.anomaly.controller;

import com.gamelog.anomaly.common.ApiResponse;
import com.gamelog.anomaly.domain.AnomalyRule;
import com.gamelog.anomaly.dto.ManageDtos.RuleRequest;
import com.gamelog.anomaly.service.RuleService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/rules")
public class RuleController {

    private final RuleService ruleService;

    public RuleController(RuleService ruleService) {
        this.ruleService = ruleService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('rule:read')")
    public ApiResponse<List<AnomalyRule>> list(
            @RequestParam(required = false) Boolean enabled) {
        return ApiResponse.ok(ruleService.list(enabled));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('rule:write')")
    public ApiResponse<AnomalyRule> create(@Valid @RequestBody RuleRequest request) {
        return ApiResponse.ok(ruleService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('rule:write')")
    public ApiResponse<AnomalyRule> update(@PathVariable Long id,
                                           @Valid @RequestBody RuleRequest request) {
        return ApiResponse.ok(ruleService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('rule:write')")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        ruleService.delete(id);
        return ApiResponse.ok();
    }
}
