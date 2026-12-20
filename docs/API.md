# API 文档

## 1. 基本信息

| 项 | 说明 |
|---|---|
| Base URL | `http://localhost:8080/api` |
| 内置控制台 | `http://localhost:8080/api/`（v1.1 起前端页面已打包进后端 jar） |
| Content-Type | `application/json; charset=UTF-8` |
| 认证方式 | `Authorization: Bearer <JWT>` |
| 时间格式 | `yyyy-MM-dd HH:mm:ss`（Asia/Shanghai） |
| 字符编码 | UTF-8 |

### 统一响应

```json
{
  "code": 0,
  "message": "success",
  "data": {},
  "timestamp": 1765351200000
}
```

- `code = 0` 表示成功；非 0 时与 HTTP 状态码一致。
- 业务错误同时返回对应的 HTTP 状态码（400/401/403/404/409/500），前端 Axios 拦截器统一处理。

### 分页结构

```json
{
  "list": [],
  "total": 760,
  "page": 1,
  "size": 10,
  "totalPages": 76
}
```

| 参数 | 默认值 | 约束 |
|---|---|---|
| `page` | 1 | ≥ 1 |
| `size` | 10 | 1 ~ 100 |

### 权限矩阵

| 权限点 | ADMIN | ANALYST | VIEWER |
|---|:---:|:---:|:---:|
| `log:read` | ✅ | ✅ | ✅ |
| `log:write` | ✅ | ✅ | ❌ |
| `log:delete` | ✅ | ❌ | ❌ |
| `server:read` | ✅ | ✅ | ✅ |
| `server:write` | ✅ | ❌ | ❌ |
| `anomaly:read` | ✅ | ✅ | ✅ |
| `anomaly:handle` | ✅ | ✅ | ❌ |
| `rule:read` | ✅ | ✅ | ✅ |
| `rule:write` | ✅ | ❌ | ❌ |

---

## 2. 认证

### 2.1 注册

`POST /auth/register` · 公开

请求：

```json
{
  "username": "newuser",
  "password": "123456",
  "email": "new@test.com"
}
```

| 字段 | 必填 | 规则 |
|---|---|---|
| `username` | 是 | 3 ~ 20 字符，唯一 |
| `password` | 是 | 6 ~ 32 字符 |
| `email` | 否 | 邮箱格式，≤ 100 字符 |

响应 `200`：

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "id": 4,
    "username": "newuser",
    "email": "new@test.com",
    "role": "ANALYST"
  },
  "timestamp": 1765351200000
}
```

用户名重复返回 `409`：`{"code":409,"message":"用户名已存在","data":null}`。

### 2.2 登录

`POST /auth/login` · 公开

```json
{
  "username": "admin",
  "password": "admin123"
}
```

响应 `200`：

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "token": "eyJhbGciOiJIUzI1NiJ9...",
    "tokenType": "Bearer",
    "expiresIn": 86400000,
    "user": {
      "id": 1,
      "username": "admin",
      "email": "admin@gamelog.local",
      "role": "ADMIN"
    }
  },
  "timestamp": 1765351200000
}
```

密码错误返回 `401`：`{"code":401,"message":"用户名或密码错误","data":null}`。

### 2.3 当前用户

`GET /auth/current` · 需登录

响应：

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "id": 1,
    "username": "admin",
    "email": "admin@gamelog.local",
    "role": "ADMIN"
  },
  "timestamp": 1765351200000
}
```

### 2.4 登出

`POST /auth/logout` · 需登录

JWT 无状态，服务端不维护会话；客户端删除本地 token 即可。响应 `{"code":0,"message":"success","data":null}`。

---

## 3. 服务器管理

### 3.1 服务器列表

`GET /servers` · `server:read`

| 参数 | 必填 | 说明 |
|---|---|---|
| `keyword` | 否 | 模糊匹配名称 / 游戏 / 主机 |
| `status` | 否 | `ONLINE` / `OFFLINE` / `MAINTENANCE` |

响应：

```json
{
  "code": 0,
  "message": "success",
  "data": [
    {
      "id": 1,
      "name": "艾欧尼亚-01",
      "gameName": "英雄联盟",
      "host": "10.20.1.11",
      "port": 7001,
      "region": "华东",
      "status": "ONLINE",
      "description": "英雄联盟一区主节点，承载排位与匹配流量",
      "createdAt": "2026-12-10 15:53:07"
    }
  ],
  "timestamp": 1765351200000
}
```

### 3.2 服务器详情

`GET /servers/{id}` · `server:read`

### 3.3 新增服务器

`POST /servers` · `server:write`

```json
{
  "name": "祖安-03",
  "gameName": "英雄联盟",
  "host": "10.20.1.13",
  "port": 7003,
  "region": "华中",
  "status": "ONLINE",
  "description": "新增节点"
}
```

| 字段 | 必填 | 规则 |
|---|---|---|
| `name` | 是 | ≤ 64 字符，唯一 |
| `gameName` | 是 | ≤ 64 字符 |
| `host` | 是 | ≤ 64 字符 |
| `port` | 是 | 1 ~ 65535 |
| `region` | 否 | ≤ 32 字符 |
| `status` | 否 | 默认 `ONLINE` |
| `description` | 否 | ≤ 255 字符 |

### 3.4 更新服务器

`PUT /servers/{id}` · `server:write`，请求体同新增。

### 3.5 更新状态

`PATCH /servers/{id}/status?status=ONLINE` · `server:write`

`status` 取值：`ONLINE`、`OFFLINE`、`MAINTENANCE`。

### 3.6 删除服务器

`DELETE /servers/{id}` · `server:write`

若该服务器下仍有日志，返回 `409`：

```json
{"code":409,"message":"该服务器下还有 160 条日志，请先清理日志后再删除","data":null}
```

---

## 4. 日志采集与检索

### 4.1 单条接入

`POST /logs` · `log:write`

```json
{
  "serverId": 1,
  "level": "ERROR",
  "logger": "GameServer",
  "message": "java.lang.OutOfMemoryError: Java heap space",
  "logTime": "2026-12-10 15:40:00",
  "traceId": "trace-a1b2c3d4",
  "playerId": "P100001"
}
```

| 字段 | 必填 | 说明 |
|---|---|---|
| `serverId` | 是 | 必须是已存在的服务器 |
| `level` | 是 | `DEBUG / INFO / WARN / ERROR / FATAL`，大小写不敏感，入库统一大写 |
| `logger` | 否 | ≤ 64 字符 |
| `message` | 是 | ≤ 1000 字符 |
| `logTime` | 否 | 缺省为当前时间；晚于当前时间会被截断为当前时间 |
| `traceId` / `playerId` | 否 | ≤ 64 字符 |

响应返回完整日志对象（含 `id`、`serverName`）。

### 4.2 批量接入

`POST /logs/batch` · `log:write`

```json
{
  "logs": [
    {"serverId": 1, "level": "INFO", "message": "玩家登录成功"},
    {"serverId": 1, "level": "WARN", "message": "网络抖动 latency=320ms"}
  ]
}
```

- 单次最多 500 条，超出返回 `400`。
- 响应：`{"code":0,"message":"success","data":{"received":2}}`。

### 4.3 日志检索

`GET /logs` · `log:read`

| 参数 | 必填 | 说明 |
|---|---|---|
| `serverId` | 否 | 服务器 ID |
| `level` | 否 | 日志级别 |
| `keyword` | 否 | 模糊匹配 `message` / `logger` / `trace_id` |
| `startTime` | 否 | `yyyy-MM-dd HH:mm:ss` |
| `endTime` | 否 | `yyyy-MM-dd HH:mm:ss` |
| `page` / `size` | 否 | 分页，默认 1 / 10 |

示例：

```
GET /api/logs?level=ERROR&serverId=1&page=1&size=10&startTime=2026-12-10%2000:00:00
```

响应：

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "list": [
      {
        "id": 759,
        "serverId": 1,
        "serverName": "艾欧尼亚-01",
        "logTime": "2026-12-10 15:53:06",
        "level": "FATAL",
        "logger": "Supervisor",
        "message": "游戏进程异常退出 signal=11 pid=24772",
        "traceId": "trace-b2242532",
        "playerId": "P449964",
        "createdAt": "2026-12-10 15:53:06"
      }
    ],
    "total": 107,
    "page": 1,
    "size": 10,
    "totalPages": 11
  },
  "timestamp": 1765351200000
}
```

开始时间晚于结束时间返回 `400`。

### 4.4 日志详情

`GET /logs/{id}` · `log:read`

### 4.5 删除日志

`DELETE /logs/{id}` · `log:delete`

---

## 5. 异常中心

### 5.1 异常列表

`GET /anomalies` · `anomaly:read`

| 参数 | 必填 | 说明 |
|---|---|---|
| `status` | 否 | `OPEN` / `ACKNOWLEDGED` / `RESOLVED` |
| `severity` | 否 | `INFO` / `WARNING` / `CRITICAL` |
| `serverId` | 否 | 服务器 ID |
| `page` / `size` | 否 | 分页 |

响应：

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "list": [
      {
        "id": 1,
        "serverId": 1,
        "serverName": "艾欧尼亚-01",
        "ruleId": 1,
        "ruleName": "错误日志风暴",
        "type": "ERROR_COUNT",
        "severity": "CRITICAL",
        "title": "艾欧尼亚-01 · 错误日志风暴",
        "description": "近 5 分钟检测到 30 条 ERROR 级别日志，超过阈值 5，疑似服务异常。",
        "metricValue": 30,
        "threshold": 5,
        "status": "OPEN",
        "detectedAt": "2026-12-10 15:53:07",
        "handledAt": null,
        "handledBy": null
      }
    ],
    "total": 4,
    "page": 1,
    "size": 10,
    "totalPages": 1
  },
  "timestamp": 1765351200000
}
```

### 5.2 异常统计

`GET /anomalies/stats` · `anomaly:read`

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "total": 4,
    "open": 4,
    "acknowledged": 0,
    "resolved": 0,
    "critical": 3
  },
  "timestamp": 1765351200000
}
```

### 5.3 处理异常

`PATCH /anomalies/{id}/handle` · `anomaly:handle`

```json
{"status": "ACKNOWLEDGED"}
```

- `ACKNOWLEDGED`：确认异常，处理中。
- `RESOLVED`：标记已解决。
- 已解决的异常再次操作返回 `409`。
- 服务端自动记录 `handled_at` 与 `handled_by`（当前登录用户）。

### 5.4 手动检测

`POST /anomalies/detect` · `anomaly:handle`

立即执行一次全量规则检测（遵守冷却去重）。

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "created": 1,
    "anomalies": [
      {
        "id": 5,
        "serverName": "诺克萨斯-02",
        "ruleName": "致命错误告警",
        "metricValue": 1,
        "threshold": 1,
        "status": "OPEN"
      }
    ]
  },
  "timestamp": 1765351200000
}
```

---

## 6. 检测规则

### 6.1 规则列表

`GET /rules` · `rule:read`

可选参数 `enabled`（`true` / `false`）。

```json
{
  "code": 0,
  "message": "success",
  "data": [
    {
      "id": 1,
      "name": "错误日志风暴",
      "ruleType": "ERROR_COUNT",
      "levelFilter": "ERROR",
      "keyword": null,
      "threshold": 5,
      "windowSeconds": 300,
      "severity": "CRITICAL",
      "enabled": true,
      "description": "5 分钟内 ERROR 日志超过 5 条即判定为服务异常",
      "createdAt": "2026-12-10 15:53:07"
    }
  ],
  "timestamp": 1765351200000
}
```

### 6.2 新增 / 更新规则

`POST /rules`、`PUT /rules/{id}` · `rule:write`

```json
{
  "name": "连接超时检测",
  "ruleType": "KEYWORD",
  "keyword": "timeout",
  "threshold": 10,
  "windowSeconds": 300,
  "severity": "WARNING",
  "enabled": true,
  "description": "5 分钟内 timeout 关键字超过 10 次"
}
```

字段约束：

| 字段 | 说明 |
|---|---|
| `ruleType` | `ERROR_COUNT` / `KEYWORD` / `LOG_RATE` |
| `levelFilter` | `ERROR_COUNT` 必填，取值 `DEBUG` ~ `FATAL` |
| `keyword` | `KEYWORD` 必填，≤ 100 字符 |
| `threshold` | ≥ 1 |
| `windowSeconds` | 30 ~ 86400 |
| `severity` | `INFO` / `WARNING` / `CRITICAL` |
| `enabled` | 默认 `true` |

### 6.3 删除规则

`DELETE /rules/{id}` · `rule:write`

已生成的历史异常保留 `rule_name` 与 `rule_id` 快照，不受影响。

---

## 7. 监控看板

所有接口需登录，无额外权限点。

### 7.1 汇总指标

`GET /dashboard/summary`

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "serverTotal": 5,
    "serverOnline": 3,
    "logTotal": 760,
    "logToday": 522,
    "errorToday": 103,
    "openAnomalies": 4,
    "criticalAnomalies": 3,
    "todayAnomalies": 4
  },
  "timestamp": 1765351200000
}
```

### 7.2 日志趋势

`GET /dashboard/trend?hours=24`

```json
{
  "code": 0,
  "message": "success",
  "data": [
    {"time": "16:00", "total": 26, "error": 6},
    {"time": "17:00", "total": 18, "error": 2}
  ],
  "timestamp": 1765351200000
}
```

`hours` 取值 1 ~ 168，按小时补齐空桶。

### 7.3 级别分布

`GET /dashboard/level-distribution?hours=24`

```json
{
  "code": 0,
  "message": "success",
  "data": [
    {"level": "INFO", "count": 520},
    {"level": "WARN", "count": 90},
    {"level": "ERROR", "count": 130},
    {"level": "FATAL", "count": 20}
  ],
  "timestamp": 1765351200000
}
```

### 7.4 服务器 TOP

`GET /dashboard/top-servers?hours=24&limit=6`

```json
{
  "code": 0,
  "message": "success",
  "data": [
    {"serverId": 1, "serverName": "艾欧尼亚-01", "total": 176, "errors": 60}
  ],
  "timestamp": 1765351200000
}
```

### 7.5 最新异常

`GET /dashboard/recent-anomalies?limit=6`

返回异常对象数组，结构同 5.1。

---

## 8. 演示模拟器

### 8.1 生成随机日志

`POST /simulator/logs?count=50&serverId=1` · `log:write`

- `count` 默认 50，范围 1 ~ 500。
- `serverId` 省略时随机选择服务器。
- 响应：`{"generated": 50}`。

### 8.2 注入故障

`POST /simulator/incident?serverId=1` · `anomaly:handle`

写入一批 OOM / 超时 / 进程退出日志，并 **只针对该服务器** 立即检测（忽略冷却）。

响应结构同 5.4。

### 8.3 重置演示数据

`POST /simulator/reset` · `ROLE_ADMIN`

清空 `log_entries` 与 `anomalies`，保留服务器、规则和用户。

---

## 9. 错误码

| HTTP | code | 场景 |
|---|---|---|
| 400 | 400 | 参数校验失败、非法级别、时间范围错误、批量超过 500 条 |
| 401 | 401 | 未携带 token、token 过期/被篡改、用户名或密码错误 |
| 403 | 403 | 权限不足（如 VIEWER 新增服务器） |
| 404 | 404 | 服务器 / 日志 / 异常 / 规则不存在 |
| 409 | 409 | 用户名重复、服务器名重复、规则名重复、重复处理已解决异常、删除有日志的服务器 |
| 500 | 500 | 未预期的服务器异常 |

错误响应示例：

```json
{"code":403,"message":"权限不足，无法执行该操作","data":null}
```

---

## 10. 调试入口

- H2 控制台：`http://localhost:8080/api/h2-console`
  - JDBC URL：`jdbc:h2:file:./data/gamelog`
  - 用户名：`sa`，密码：空
- 接口前缀：`/api`，例如登录 `POST http://localhost:8080/api/auth/login`。
