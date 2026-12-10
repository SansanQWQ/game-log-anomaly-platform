package com.gamelog.anomaly.dao;

import com.gamelog.anomaly.domain.AnomalyRule;

import java.util.List;

public interface AnomalyRuleDao {

    List<AnomalyRule> findAll(Boolean enabled);

    AnomalyRule findById(Long id);

    Long insert(AnomalyRule rule);

    int update(AnomalyRule rule);

    int delete(Long id);

    long count();

    boolean existsByName(String name);
}
