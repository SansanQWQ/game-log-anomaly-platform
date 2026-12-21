# 后端服务

Spring Boot 3.5.8 + Spring Security 6 + JWT + Spring JDBC 实现的游戏日志采集与异常分析后端。

## 运行

```bash
# 默认 H2 文件数据库，零配置
mvnw.cmd spring-boot:run        # Windows
./mvnw spring-boot:run          # macOS / Linux

# 使用 MySQL（先创建 gamelog 数据库）
mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=mysql
```

启动后：

- API：<http://localhost:8080/api>
- 内置控制台：<http://localhost:8080/api/>（v1.1 起前端页面已打包进后端）
- H2 控制台：<http://localhost:8080/api/h2-console>
  - JDBC URL：`jdbc:h2:file:./data/gamelog`
  - 用户名：`sa`，密码为空

## 测试

```bash
mvnw.cmd test
```

26 个测试，使用 H2 内存库，不依赖本机 MySQL。

## 配置

| 文件 | 说明 |
|---|---|
| `src/main/resources/application.yml` | 默认 H2、JWT、检测间隔、初始化开关 |
| `src/main/resources/application-mysql.yml` | MySQL profile，支持 `MYSQL_HOST/PORT/DB/USER/PASSWORD` 环境变量 |
| `src/main/resources/schema.sql` | 建表脚本，H2 与 MySQL 8 兼容 |

关键配置：

```yaml
app:
  jwt:
    secret: ${APP_JWT_SECRET:...}   # 生产必须覆盖
    expiration-ms: 86400000
  detection:
    interval-ms: 30000              # 定时检测间隔
    cooldown-minutes: 10            # 告警冷却
  seed:
    enabled: true                   # 是否写入演示数据
```

## 目录说明

```text
src/main/java/com/gamelog/anomaly/
├── common/       统一响应、分页、业务异常、全局异常处理、当前用户
├── config/       Spring Security、JWT Filter、CORS、Jackson、数据初始化
├── controller/   Auth / Server / Log / Anomaly / Rule / Dashboard / Simulator
├── dao/          JdbcTemplate 数据访问与 RowMapper
├── domain/       User / GameServer / LogEntry / AnomalyRule / Anomaly
├── dto/          请求、查询、响应 DTO（Java Record）
├── service/      业务服务、异常检测引擎、日志样本生成器、模拟器
└── util/         JwtUtil
```

核心类：

- `SecurityConfig`：过滤器链、URL 放行、401/403 JSON、CORS。
- `JwtAuthenticationFilter`：解析 `Bearer` token 并写入 `SecurityContext`。
- `AnomalyDetectionService`：规则扫描、指标统计、冷却去重。
- `LogEntryDaoImpl`：日志动态条件查询、分页、批量插入、看板聚合 SQL。
- `DataInitializer`：首次启动写入演示账号、服务器、规则、日志并检测。

完整接口说明见 [../docs/API.md](../docs/API.md)。
