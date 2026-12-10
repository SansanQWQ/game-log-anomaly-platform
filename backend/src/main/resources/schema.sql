-- ============================================================
-- 游戏服务器日志采集与异常分析系统 - 数据库结构
-- 兼容 H2 (MODE=MySQL) 与 MySQL 8.x
-- ============================================================

CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(100) NOT NULL,
    email VARCHAR(100),
    role VARCHAR(20) NOT NULL DEFAULT 'VIEWER',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS game_servers (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(64) NOT NULL,
    game_name VARCHAR(64) NOT NULL,
    host VARCHAR(64) NOT NULL,
    port INT NOT NULL,
    region VARCHAR(32),
    status VARCHAR(16) NOT NULL DEFAULT 'ONLINE',
    description VARCHAR(255),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS log_entries (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    server_id BIGINT NOT NULL,
    log_time DATETIME NOT NULL,
    log_level VARCHAR(10) NOT NULL,
    logger VARCHAR(64),
    message VARCHAR(1000) NOT NULL,
    trace_id VARCHAR(64),
    player_id VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS anomaly_rules (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    rule_type VARCHAR(20) NOT NULL,
    level_filter VARCHAR(10),
    keyword VARCHAR(100),
    threshold INT NOT NULL,
    window_seconds INT NOT NULL DEFAULT 300,
    severity VARCHAR(10) NOT NULL DEFAULT 'WARNING',
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    description VARCHAR(255),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS anomalies (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    server_id BIGINT NOT NULL,
    rule_id BIGINT,
    rule_name VARCHAR(100),
    anomaly_type VARCHAR(20) NOT NULL,
    severity VARCHAR(10) NOT NULL,
    title VARCHAR(200) NOT NULL,
    description VARCHAR(500),
    metric_value INT NOT NULL DEFAULT 0,
    threshold INT NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    detected_at DATETIME NOT NULL,
    handled_at DATETIME,
    handled_by VARCHAR(50)
);
