package com.gamelog.anomaly.service;

import com.gamelog.anomaly.common.BusinessException;
import com.gamelog.anomaly.dao.AnomalyRuleDao;
import com.gamelog.anomaly.domain.AnomalyRule;
import com.gamelog.anomaly.dto.ManageDtos.RuleRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
public class RuleService {

    private static final Set<String> RULE_TYPES = Set.of("ERROR_COUNT", "KEYWORD", "LOG_RATE");
    private static final Set<String> SEVERITIES = Set.of("INFO", "WARNING", "CRITICAL");
    private static final Set<String> LEVELS = Set.of("DEBUG", "INFO", "WARN", "ERROR", "FATAL");

    private final AnomalyRuleDao ruleDao;

    public RuleService(AnomalyRuleDao ruleDao) {
        this.ruleDao = ruleDao;
    }

    public List<AnomalyRule> list(Boolean enabled) {
        return ruleDao.findAll(enabled);
    }

    public AnomalyRule get(Long id) {
        AnomalyRule rule = ruleDao.findById(id);
        if (rule == null) {
            throw BusinessException.notFound("规则");
        }
        return rule;
    }

    @Transactional
    public AnomalyRule create(RuleRequest request) {
        if (ruleDao.existsByName(request.name().trim())) {
            throw BusinessException.conflict("规则名称已存在");
        }
        AnomalyRule rule = new AnomalyRule();
        apply(rule, request);
        rule.setId(ruleDao.insert(rule));
        return rule;
    }

    @Transactional
    public AnomalyRule update(Long id, RuleRequest request) {
        AnomalyRule rule = get(id);
        AnomalyRule sameName = ruleDao.findAll(null).stream()
                .filter(item -> item.getName().equals(request.name().trim())
                        && !item.getId().equals(id))
                .findFirst()
                .orElse(null);
        if (sameName != null) {
            throw BusinessException.conflict("规则名称已存在");
        }
        apply(rule, request);
        ruleDao.update(rule);
        return rule;
    }

    @Transactional
    public void delete(Long id) {
        get(id);
        ruleDao.delete(id);
    }

    private void apply(AnomalyRule rule, RuleRequest request) {
        String ruleType = request.ruleType().trim().toUpperCase();
        if (!RULE_TYPES.contains(ruleType)) {
            throw new BusinessException(400, "规则类型只能是 ERROR_COUNT、KEYWORD 或 LOG_RATE");
        }
        String severity = request.severity().trim().toUpperCase();
        if (!SEVERITIES.contains(severity)) {
            throw new BusinessException(400, "严重级别只能是 INFO、WARNING 或 CRITICAL");
        }

        String levelFilter = null;
        String keyword = null;
        if ("ERROR_COUNT".equals(ruleType)) {
            levelFilter = request.levelFilter() == null
                    ? "ERROR" : request.levelFilter().trim().toUpperCase();
            if (!LEVELS.contains(levelFilter)) {
                throw new BusinessException(400, "日志级别过滤条件不合法");
            }
        } else if ("KEYWORD".equals(ruleType)) {
            if (request.keyword() == null || request.keyword().isBlank()) {
                throw new BusinessException(400, "关键字规则必须填写关键字");
            }
            keyword = request.keyword().trim();
        }

        rule.setName(request.name().trim());
        rule.setRuleType(ruleType);
        rule.setLevelFilter(levelFilter);
        rule.setKeyword(keyword);
        rule.setThreshold(request.threshold());
        rule.setWindowSeconds(request.windowSeconds());
        rule.setSeverity(severity);
        rule.setEnabled(request.enabled() == null || request.enabled());
        rule.setDescription(request.description());
    }
}
