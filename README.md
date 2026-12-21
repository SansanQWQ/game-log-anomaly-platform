# GameLog Sentinel · 游戏服务器日志采集与异常分析系统

面向游戏服务器运维场景的后端系统：统一接入多区服日志，按可配置规则实时检测错误风暴、内存溢出、连接超时与日志量突增，并提供从“发现异常”到“确认 / 解决”的完整处置闭环。

> 工业互联网应用系统后端技术 · 期末大作业
>
> 技术栈与课程示例保持一致：Spring Boot 3.5 + Spring Security/JWT + Spring JDBC + MySQL/H2；前端 Vue 3 + Element Plus。

![监控总览](docs/screenshots/02-dashboard.png)

## 目录

- [功能特性](#功能特性)
- [技术栈](#技术栈)
- [系统架构](#系统架构)
- [快速开始](#快速开始)
- [演示账号](#演示账号)
- [使用 MySQL](#使用-mysql)
- [页面预览](#页面预览)
- [项目结构](#项目结构)
- [核心设计](#核心设计)
- [API 概览](#api-概览)
- [测试](#测试)
- [答辩演示流程](#答辩演示流程)
- [文档](#文档)

## 功能特性

| 模块 | 能力 |
|---|---|
| 认证与权限 | 注册、登录、JWT 无状态认证、BCrypt 密码加密、`ADMIN / ANALYST / VIEWER` 三级角色 + 细粒度权限点 |
| 服务器管理 | 游戏服务器节点增删改查、在线 / 离线 / 维护状态切换、按名称与游戏检索 |
| 日志采集 | 单条接入、批量接入（单次最多 500 条）、级别与时间校验、服务器归属校验 |
| 日志检索 | 按服务器、级别、关键字、时间范围组合过滤，服务端分页，详情查看，管理员删除 |
| 异常检测 | 错误计数、关键字匹配、日志量突增三类规则；每 30 秒定时扫描；冷却时间去重 |
| 异常处置 | 异常列表与统计、确认（ACKNOWLEDGED）、解决（RESOLVED）、处理人与处理时间留痕 |
| 监控看板 | 服务器在线数、今日日志 / 错误量、待处理异常、24 小时趋势、级别分布、服务器 TOP、最新异常 |
| 演示模拟器 | 随机生成日志、一键注入 OOM / 超时故障并立即检测、重置演示数据 |
| 演示体验 | 看板“演示三步”快捷入口、顶部“演示指引”抽屉、模拟故障结果弹窗、OOM / 超时通俗解释 |
| 单文件运行 | 前端构建产物打包进后端 jar，只需 JDK 17 即可运行完整系统 |

## 技术栈

**后端**

- Java 17、Spring Boot 3.5.8、Maven
- Spring Web、Spring Security 6、Spring JDBC（`JdbcTemplate`，不引入 JPA/MyBatis）
- JWT：`jjwt 0.12.3`（HS256）
- 数据库：H2（默认，文件模式，开箱即用）/ MySQL 8（`mysql` profile）
- 测试：JUnit 5、MockMvc、AssertJ

**前端**

- Vue 3（Composition API）、Vue Router 4、Vite 5
- Element Plus、ECharts 5、Axios
- 前端路由守卫 + Axios 拦截器统一注入 `Authorization: Bearer <token>`

## 系统架构

```mermaid
flowchart LR
    subgraph Client["浏览器 / 游戏服务器"]
        UI["Vue3 控制台"]
        Agent["日志上报方<br/>（模拟器 / 采集 Agent）"]
    end

    subgraph Backend["Spring Boot 后端 (/api)"]
        Filter["JWT 认证过滤器"]
        Security["Spring Security<br/>URL + 方法级鉴权"]
        Auth["AuthController"]
        LogC["LogController"]
        AnoC["AnomalyController"]
        DashC["DashboardController"]
        Svc["Service 层<br/>LogService / GameServerService / RuleService"]
        Engine["AnomalyDetectionService<br/>@Scheduled 每 30s"]
        Repo["DAO 层<br/>JdbcTemplate"]
    end

    DB[("H2 / MySQL")]
    UI -->|REST + JWT| Filter
    Agent -->|POST /logs/batch| Filter
    Filter --> Security --> Auth & LogC & AnoC & DashC
    LogC --> Svc
    Svc --> Repo
    Engine --> Repo
    Repo --> DB
    Engine -->|生成异常| Repo
```

## 快速开始

### 环境要求

- JDK 17+
- Maven 3.9+（项目自带 Maven Wrapper，可省略）
- Node.js 18+（仅前端开发模式需要）
- MySQL 8（可选，默认使用 H2）

### 方式一：一键演示（推荐，只需 JDK 17）

```bash
cd backend
# Windows
mvnw.cmd spring-boot:run
# macOS / Linux
./mvnw spring-boot:run
```

也可以先打包，再运行单个 jar（前端页面已包含在内）：

```bash
cd backend
mvnw.cmd -DskipTests package
java -jar target/game-log-anomaly-backend-1.2.0.jar
```

打开 <http://localhost:8080/api/> 即可使用完整系统，**不需要启动 Node 或 MySQL**。Windows 用户也可以直接双击项目根目录的 `start-demo.bat`。

首次启动会自动建表并写入演示数据：3 个账号、5 台服务器、5 条规则、760 条近 24 小时日志，并立即检测出 4 条异常。

- 页面地址：<http://localhost:8080/api/>
- 接口地址：<http://localhost:8080/api>
- H2 控制台：<http://localhost:8080/api/h2-console>（JDBC URL：`jdbc:h2:file:./data/gamelog`，用户名 `sa`，密码为空）

### 方式二：前端开发模式

```bash
cd frontend
pnpm install
pnpm dev
```

访问 <http://localhost:3000>。Vite 已把 `/api` 代理到 `http://localhost:8080`。

### 运行测试

```bash
cd backend
mvn test
```

共 26 个测试，覆盖 JWT、注册登录、密码复杂度、匿名访问 401、VIEWER 越权 403、管理员修改用户角色、日志过滤分页、异常检测阈值与冷却去重、服务器与规则维护、看板统计、异常统计、单文件模式静态页面可访问。

## 演示账号

| 用户名 | 密码 | 角色 | 说明 |
|---|---|---|---|
| `admin` | `admin123` | ADMIN | 全部权限，可管理服务器与规则、删除日志 |
| `analyst` | `analyst123` | ANALYST | 可接入日志、运行检测、处理异常 |
| `viewer` | `viewer123` | VIEWER | 只读，用于演示 403 越权拦截 |

> 演示账号仅用于课程展示，生产环境请修改密码并通过环境变量注入 JWT 密钥。

## 使用 MySQL

默认 H2 是为了让老师和同学 **clone 后零配置运行**。课程要求使用 MySQL 时：

```sql
CREATE DATABASE IF NOT EXISTS gamelog
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_general_ci;
```

```bash
cd backend
# 默认连接 localhost:3306/gamelog，root/123456，可通过环境变量覆盖
mvn spring-boot:run -Dspring-boot.run.profiles=mysql
```

可覆盖的环境变量：

| 变量 | 默认值 |
|---|---|
| `MYSQL_HOST` | `localhost` |
| `MYSQL_PORT` | `3306` |
| `MYSQL_DB` | `gamelog` |
| `MYSQL_USER` | `root` |
| `MYSQL_PASSWORD` | `123456` |
| `APP_JWT_SECRET` | 内置演示密钥（生产必须替换） |

`schema.sql` 同时兼容 H2（MySQL 模式）与 MySQL 8，启动时自动建表；`DataInitializer` 只在表为空时写入演示数据，不会覆盖已有数据。

## 页面预览

| 登录 | 日志检索 |
|---|---|
| ![登录](docs/screenshots/01-login.png) | ![日志](docs/screenshots/04-logs.png) |

| 服务器管理 | 异常中心 |
|---|---|
| ![服务器](docs/screenshots/03-servers.png) | ![异常](docs/screenshots/05-anomalies.png) |

| 监控总览 | 检测规则 |
|---|---|
| ![看板](docs/screenshots/02-dashboard.png) | ![规则](docs/screenshots/06-rules.png) |

| 演示三步 | 演示指引 |
|---|---|
| ![演示三步](docs/screenshots/02-dashboard.png) | ![演示指引](docs/screenshots/07-demo-guide.png) |

## 项目结构

```text
game-log-anomaly-platform/
├── backend/
│   ├── pom.xml
│   ├── mvnw / mvnw.cmd                  # Maven Wrapper
│   └── src/
│       ├── main/java/com/gamelog/anomaly/
│       │   ├── GameLogApplication.java
│       │   ├── common/                  # ApiResponse / PageResult / 全局异常 / 当前用户
│       │   ├── config/                  # Security / JWT Filter / CORS / Jackson / 数据初始化
│       │   ├── controller/              # Auth、Server、Log、Anomaly、Rule、Dashboard、Simulator
│       │   ├── dao/                     # JdbcTemplate 实现（用户、服务器、日志、规则、异常）
│       │   ├── domain/                  # User、GameServer、LogEntry、AnomalyRule、Anomaly
│       │   ├── dto/                     # 请求 / 响应 / 查询 DTO
│       │   ├── service/                 # 业务服务 + 异常检测引擎 + 日志模拟器
│       │   └── util/JwtUtil.java
│       ├── main/resources/
│       │   ├── application.yml          # 默认 H2
│       │   ├── application-mysql.yml    # MySQL profile
│       │   ├── schema.sql
│       │   └── static/                  # 内置前端页面（单文件模式）
│       └── test/                        # 26 个测试
├── frontend/
│   ├── src/
│   │   ├── api/                         # Axios 实例与各模块 API
│   │   ├── components/                  # StatCard、LevelTag
│   │   ├── layouts/MainLayout.vue
│   │   ├── router/
│   │   ├── utils/                       # auth / format
│   │   └── views/                       # Login、Register、Dashboard、Servers、Logs、Anomalies、Rules
│   └── vite.config.js
├── docs/
│   ├── API.md
│   ├── 数据库设计.md
│   ├── 系统设计说明.md
│   ├── 演示脚本.md
│   ├── 三分钟演示小抄.md
│   └── screenshots/
├── start-demo.bat
└── README.md
```

## 核心设计

### 异常检测引擎

三类规则（`anomaly_rules.rule_type`）：

| 类型 | 含义 | 判定方式 |
|---|---|---|
| `ERROR_COUNT` | 错误日志风暴 | 窗口内指定级别（默认 ERROR/FATAL）日志数 ≥ 阈值 |
| `KEYWORD` | 关键字命中 | 窗口内 `message LIKE %keyword%` 的日志数 ≥ 阈值 |
| `LOG_RATE` | 日志量突增 | 窗口内该服务器日志总量 ≥ 阈值 |

检测流程：

```text
每 30 秒（@Scheduled）或手动触发
  └─ 读取启用的规则 + 全部服务器
       └─ 对每台服务器、每条规则，在 [now - window, now] 内统计指标
            ├─ 指标 < 阈值 → 跳过
            ├─ 10 分钟冷却内已存在未解决异常 → 跳过（防止重复告警）
            └─ 写入 anomalies（OPEN），记录指标值、阈值、规则快照
```

- 规则窗口默认 300 秒，可按规则配置（30 秒 ~ 24 小时）。
- 异常记录保存 `rule_name`、`anomaly_type`、`severity` 快照，删除规则不会影响历史异常。
- “模拟一次故障”会忽略冷却，只针对目标服务器立即检测，保证演示时每次都有新异常。
- 实现：`backend/src/main/java/com/gamelog/anomaly/service/AnomalyDetectionService.java`

### 安全设计

```mermaid
sequenceDiagram
    participant U as 前端
    participant S as SecurityFilterChain
    participant A as AuthController
    participant J as JwtUtil

    U->>A: POST /auth/login {username,password}
    A->>A: AuthenticationManager 校验（CustomUserDetailsService + BCrypt）
    A->>J: generateToken(username, role)
    J-->>A: JWT（sub + role + exp）
    A-->>U: {token, user}
    U->>S: GET /logs  Authorization: Bearer <token>
    S->>J: 校验签名 / 过期时间
    S->>S: 加载用户权限，写入 SecurityContext
    S-->>U: 200 + 数据（或 401/403 JSON）
```

- 密码只存 BCrypt 密文，注册与登录共用同一个 `PasswordEncoder`。
- JWT 无状态：`SessionCreationPolicy.STATELESS`，服务端不保存会话；登出由客户端删除 token。
- URL 级：除注册、登录、H2 控制台外全部需要认证。
- 方法级：`@PreAuthorize("hasAuthority('log:write')")` 等，角色与权限点映射见 `RolePermissions`。
- 统一 401 / 403 JSON 响应，前端拦截器在 401 时清除本地 token 并跳转登录页。

## API 概览

完整请求/响应示例见 [docs/API.md](docs/API.md)。

| 方法 | 路径 | 权限 | 说明 |
|---|---|---|---|
| POST | `/api/auth/register` | 公开 | 注册（默认 ANALYST） |
| POST | `/api/auth/login` | 公开 | 登录，返回 JWT |
| GET | `/api/auth/current` | 登录 | 当前用户 |
| POST | `/api/auth/logout` | 登录 | 登出（客户端删 token） |
| GET | `/api/servers` | `server:read` | 服务器列表 |
| POST/PUT/DELETE | `/api/servers/**` | `server:write` | 服务器维护 |
| PATCH | `/api/servers/{id}/status` | `server:write` | 切换在线状态 |
| POST | `/api/logs` | `log:write` | 单条日志接入 |
| POST | `/api/logs/batch` | `log:write` | 批量日志接入 |
| GET | `/api/logs` | `log:read` | 日志分页检索 |
| DELETE | `/api/logs/{id}` | `log:delete` | 删除日志 |
| GET | `/api/anomalies` | `anomaly:read` | 异常分页列表 |
| PATCH | `/api/anomalies/{id}/handle` | `anomaly:handle` | 确认 / 解决异常 |
| POST | `/api/anomalies/detect` | `anomaly:handle` | 手动触发检测 |
| GET | `/api/rules` | `rule:read` | 规则列表 |
| POST/PUT/DELETE | `/api/rules/**` | `rule:write` | 规则维护 |
| GET | `/api/dashboard/*` | 登录 | summary / trend / level-distribution / top-servers / recent-anomalies |
| POST | `/api/simulator/logs` | `log:write` | 生成模拟日志 |
| POST | `/api/simulator/incident` | `anomaly:handle` | 注入故障并检测 |
| POST | `/api/simulator/reset` | `ROLE_ADMIN` | 清空日志与异常 |

统一响应：

```json
{
  "code": 0,
  "message": "success",
  "data": {},
  "timestamp": 1765351200000
}
```

## 测试

```bash
cd backend
mvn test
```

| 测试类 | 覆盖内容 |
|---|---|
| `JwtUtilTest` | 生成/解析、角色声明、篡改拒绝、过期拒绝 |
| `AuthAndSecurityTest` | 注册写入 BCrypt、弱密码 400、登录返回 token、匿名 401、VIEWER 403、重复注册 409、单文件模式首页可匿名访问 |
| `LogApiTest` | 级别过滤、分页、服务器名称关联、级别归一化、非法级别 400 |
| `AnomalyDetectionTest` | 错误计数触发、阈值不足不触发、关键字规则、冷却去重 |
| `MoreApiTest` | 服务器新增/修改/删除冲突、规则增删改查、批量日志、看板汇总/趋势/分布/TOP、异常统计、观察员越权、管理员修改用户角色 |

测试使用 H2 内存库与 `test` profile，不依赖本机 MySQL，也不会写入演示数据库。

## 答辩演示流程

见 [docs/演示脚本.md](docs/演示脚本.md)。推荐 5 分钟路线：

1. 使用 `admin / admin123` 登录，展示监控总览与 24 小时趋势。
2. 进入日志检索，按 `ERROR` 过滤，打开一条 OOM 日志详情。
3. 回到看板点击“模拟一次故障”，弹窗会列出新增异常，点“去处理异常”。
4. 进入异常中心，先“确认”再“解决”，展示状态与处理人留痕。
5. 进入检测规则，展示三类规则与启停；用 `viewer` 账号演示 403 越权拦截。

页面顶部还有 **“演示指引”** 按钮，忘记下一步时可以随时打开。

## 文档

- [API 文档](docs/API.md)
- [数据库设计](docs/数据库设计.md)
- [系统设计说明](docs/系统设计说明.md)
- [答辩演示脚本](docs/演示脚本.md)
- [三分钟演示小抄](docs/三分钟演示小抄.md)

## 更新记录

### 最新更新

- 注册密码必须同时包含字母和数字（6~32 位）
- 管理员新增“用户权限”页面，可修改其他用户的角色
- 系统至少保留一个管理员；观察员不能访问用户权限页面
- 新增 2 个测试，测试总数 26 个

### v1.2.0

- 补充 10 个功能测试，测试总数达到 24 个
- 覆盖服务器新增/修改/删除冲突、规则增删改查、批量日志、看板汇总/趋势/分布/TOP、异常统计、观察员越权
- 测试全部通过，使用 H2 内存库，不依赖 MySQL

### v1.1.0

- 适老化/新手友好改造：看板新增“演示三步”，顶部新增“演示指引”抽屉
- 模拟故障后弹出结果清单，可一键进入异常中心
- 异常中心增加处理流程提示、异常类型通俗解释；日志详情增加 OOM / 超时通俗解释
- 检测规则增加类型说明，日志检索支持从看板带 `ERROR` 条件跳转
- 新增单文件运行模式：前端打包进后端 jar，只需 JDK 17 即可运行
- 新增 1 个静态页面访问测试，测试总数 14 个

### v1.0.0

- 初始完整版本：日志采集、三类规则检测、监控看板、异常处置闭环、JWT 权限

## 说明

- 本项目基于老师提供的 Spring Boot 图书管理示例（Spring Security + JWT + JdbcTemplate）与 Vue 3 前端示例改造，业务领域替换为“游戏服务器日志采集与异常分析”。
- 默认使用 H2 是为了降低运行门槛；`mysql` profile 用于课程要求的 MySQL 环境。
- 日志采集接口模拟了游戏服务器 / 采集 Agent 的上报行为，实际生产可替换为 Filebeat、Fluent Bit 或消息队列消费者。
