# 前端控制台

Vue 3 + Vite 5 + Element Plus + ECharts 实现的 GameLog Sentinel 管理控制台。

## 运行

```bash
pnpm install
pnpm dev
```

访问 <http://localhost:3000>。Vite 将 `/api` 代理到 `http://localhost:8080`。

也支持 npm：

```bash
npm install
npm run dev
```

## 构建

```bash
pnpm build
pnpm preview
```

产物在 `dist/`，部署时将 `/api` 反向代理到后端即可。

**单文件模式（v1.1+）**：前端使用 hash 路由并以 `/api/` 为资源前缀构建，复制到后端 `src/main/resources/static` 后，只需 JDK 即可运行完整系统：

```bash
VITE_ROUTER_MODE=hash pnpm build --base=/api/
# 将 dist/ 内容复制到 ../backend/src/main/resources/static/
```

## 页面

| 路由 | 页面 | 说明 |
|---|---|---|
| `/login` | 登录 | JWT 登录，演示账号一键填充 |
| `/register` | 注册 | 注册后默认 ANALYST |
| `/dashboard` | 监控总览 | 指标卡、趋势、级别分布、服务器 TOP、最新异常 |
| `/servers` | 服务器管理 | 增删改查、状态切换（ADMIN） |
| `/logs` | 日志检索 | 多条件过滤、分页、详情抽屉、日志接入 |
| `/anomalies` | 异常中心 | 统计、筛选、确认/解决、立即检测 |
| `/rules` | 检测规则 | 规则增删改查、启停（ADMIN） |

## 目录

```text
src/
├── api/            Axios 实例与各模块接口
├── components/     StatCard、LevelTag
├── layouts/        MainLayout（侧边栏 + 顶栏）
├── router/         路由与登录守卫
├── utils/          auth（token/权限）、format（字典/格式化）
├── views/          7 个页面
├── App.vue
├── main.js
└── style.css
```

## 认证与权限

- 登录成功后 token 与用户信息写入 `localStorage`。
- `api/request.js` 请求拦截器统一注入 `Authorization: Bearer <token>`。
- 响应 401 时清除 token 并跳转登录页。
- 路由守卫：未登录访问业务页会跳转 `/login?redirect=...`。
- 页面按钮根据 `utils/auth.js` 中的权限点显示/隐藏；真正的权限校验在后端。
