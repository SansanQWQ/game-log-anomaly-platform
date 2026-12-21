<template>
  <div class="layout">
    <aside class="sidebar">
      <div class="brand">
        <div class="brand-mark">GL</div>
        <div class="brand-text">
          <strong>GameLog</strong>
          <span>Sentinel</span>
        </div>
      </div>

      <div class="menu-label">工作台</div>
      <el-menu :default-active="activePath" router class="side-menu" :collapse="false">
        <el-menu-item v-for="item in visibleMenus" :key="item.path" :index="item.path">
          <el-icon><component :is="item.icon" /></el-icon>
          <span>{{ item.title }}</span>
        </el-menu-item>
      </el-menu>

      <div class="sidebar-footer">
        <div class="mini-user">
          <div class="avatar">{{ initial }}</div>
          <div class="mini-info">
            <strong>{{ user.username }}</strong>
            <span>{{ roleLabel(user.role) }}</span>
          </div>
          <el-tooltip content="退出登录" placement="top">
            <el-button link class="logout-icon" @click="handleLogout">
              <el-icon><SwitchButton /></el-icon>
            </el-button>
          </el-tooltip>
        </div>
      </div>
    </aside>

    <div class="main">
      <header class="topbar">
        <div class="title-block">
          <h1>{{ pageTitle }}</h1>
          <p>{{ pageSubtitle }}</p>
        </div>
        <div class="topbar-right">
          <div class="live-pill"><span class="dot"></span> 检测引擎运行中</div>
          <el-button class="guide-btn" @click="guideVisible = true">
            <el-icon><Guide /></el-icon>
            <span>演示指引</span>
          </el-button>
          <el-dropdown @command="onCommand">
            <div class="user-chip">
              <div class="avatar sm">{{ initial }}</div>
              <span>{{ user.username }}</span>
              <el-icon><ArrowDown /></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item disabled>{{ roleLabel(user.role) }}</el-dropdown-item>
                <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>

      <main class="content">
        <router-view v-slot="{ Component }">
          <transition name="page" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </main>
    </div>

    <el-drawer v-model="guideVisible" title="三分钟演示路线" size="420px">
      <div class="guide-body">
        <p class="guide-intro">不确定怎么演示？按下面顺序点就行。</p>
        <div class="guide-step" @click="go('/dashboard')">
          <b>1</b>
          <div>
            <strong>看总览</strong>
            <span>先讲服务器、今日日志和待处理异常</span>
          </div>
        </div>
        <div class="guide-step" @click="go('/logs?level=ERROR')">
          <b>2</b>
          <div>
            <strong>看一条错误日志</strong>
            <span>筛选 ERROR，点开详情</span>
          </div>
        </div>
        <div class="guide-step" @click="go('/dashboard')">
          <b>3</b>
          <div>
            <strong>模拟一次故障</strong>
            <span>回看板点“模拟一次故障”，会新增异常</span>
          </div>
        </div>
        <div class="guide-step" @click="go('/anomalies')">
          <b>4</b>
          <div>
            <strong>处理异常</strong>
            <span>先确认，再标记解决</span>
          </div>
        </div>
        <div class="guide-step" @click="go('/rules')">
          <b>5</b>
          <div>
            <strong>看检测规则</strong>
            <span>说明三类规则即可</span>
          </div>
        </div>
        <div class="guide-accounts">
          <span>演示账号</span>
          <code>admin / admin123</code>
          <code>analyst / analyst123</code>
          <code>viewer / viewer123</code>
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { clearAuth, getUser, isAdmin, roleLabel } from '../utils/auth'
import { logout } from '../api/auth'

const route = useRoute()
const router = useRouter()
const guideVisible = ref(false)

const menus = [
  { path: '/dashboard', title: '监控总览', icon: 'DataLine' },
  { path: '/servers', title: '服务器管理', icon: 'Monitor' },
  { path: '/logs', title: '日志检索', icon: 'Document' },
  { path: '/anomalies', title: '异常中心', icon: 'WarningFilled' },
  { path: '/rules', title: '检测规则', icon: 'SetUp' },
  { path: '/users', title: '用户权限', icon: 'User', adminOnly: true }
]

const visibleMenus = computed(() => menus.filter((item) => !item.adminOnly || isAdmin()))

const user = computed(() => getUser() || { username: '未登录', role: 'VIEWER' })
const initial = computed(() => (user.value.username || 'G').slice(0, 1).toUpperCase())
const activePath = computed(() => route.path)
const pageTitle = computed(() => route.meta.title || 'GameLog Sentinel')
const pageSubtitle = computed(() => route.meta.subtitle || '')

async function doLogout() {
  try {
    await logout()
  } catch (e) {
    // 无状态 JWT，登出接口失败也不影响本地清理
  }
  clearAuth()
  ElMessage.success('已退出登录')
  router.push('/login')
}

async function handleLogout() {
  try {
    await ElMessageBox.confirm('确定要退出登录吗？', '提示', {
      confirmButtonText: '退出',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await doLogout()
  } catch (e) {
    // 用户取消
  }
}

function onCommand(command) {
  if (command === 'logout') {
    handleLogout()
  }
}

function go(path) {
  guideVisible.value = false
  router.push(path)
}
</script>

<style scoped>
.layout {
  display: flex;
  min-height: 100vh;
  background: var(--bg);
}

.sidebar {
  position: fixed;
  inset: 0 auto 0 0;
  z-index: 20;
  display: flex;
  flex-direction: column;
  width: 232px;
  padding: 22px 14px 16px;
  background: linear-gradient(180deg, #141a2e 0%, #101528 60%, #0d1223 100%);
  color: #cbd5e1;
}

.brand {
  display: flex;
  align-items: center;
  gap: 11px;
  padding: 0 8px 22px;
}

.brand-mark {
  display: grid;
  place-items: center;
  width: 38px;
  height: 38px;
  border-radius: 11px;
  background: linear-gradient(135deg, #5b8cff, #3b5bdb);
  color: #fff;
  font-size: 14px;
  font-weight: 800;
  letter-spacing: 0.5px;
  box-shadow: 0 8px 18px rgba(79, 124, 255, 0.35);
}

.brand-text {
  display: flex;
  flex-direction: column;
  line-height: 1.15;
}

.brand-text strong {
  color: #fff;
  font-size: 16px;
  letter-spacing: 0.2px;
}

.brand-text span {
  color: #7c8db5;
  font-size: 11px;
  letter-spacing: 2.4px;
  text-transform: uppercase;
}

.menu-label {
  padding: 0 12px 8px;
  font-size: 11px;
  letter-spacing: 1.6px;
  color: #5d6b8c;
}

.side-menu {
  --el-menu-bg-color: transparent;
  --el-menu-text-color: #aab6d0;
  --el-menu-hover-bg-color: rgba(255, 255, 255, 0.06);
  --el-menu-active-color: #ffffff;
  border-right: none;
}

.side-menu :deep(.el-menu-item) {
  height: 44px;
  margin-bottom: 6px;
  border-radius: 10px;
  font-size: 14px;
}

.side-menu :deep(.el-menu-item.is-active) {
  background: linear-gradient(90deg, rgba(79, 124, 255, 0.9), rgba(79, 124, 255, 0.55));
  box-shadow: 0 8px 18px rgba(79, 124, 255, 0.22);
}

.side-menu :deep(.el-menu-item .el-icon) {
  font-size: 17px;
}

.sidebar-footer {
  margin-top: auto;
  padding: 12px 6px 0;
  border-top: 1px solid rgba(255, 255, 255, 0.07);
}

.mini-user {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px;
  border-radius: 12px;
}

.avatar {
  display: grid;
  place-items: center;
  width: 36px;
  height: 36px;
  border-radius: 10px;
  background: linear-gradient(135deg, #5b8cff, #8b5cf6);
  color: #fff;
  font-weight: 700;
  flex-shrink: 0;
}

.avatar.sm {
  width: 28px;
  height: 28px;
  border-radius: 8px;
  font-size: 12px;
}

.mini-info {
  display: flex;
  flex-direction: column;
  min-width: 0;
  flex: 1;
}

.mini-info strong {
  color: #e9eefb;
  font-size: 13px;
  overflow: hidden;
  text-overflow: ellipsis;
}

.mini-info span {
  color: #7383a8;
  font-size: 11px;
}

.logout-icon {
  color: #7383a8;
}

.main {
  flex: 1;
  min-width: 0;
  margin-left: 232px;
}

.topbar {
  position: sticky;
  top: 0;
  z-index: 10;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 18px 30px 14px;
  background: rgba(244, 246, 251, 0.86);
  backdrop-filter: blur(12px);
}

.title-block h1 {
  margin: 0;
  font-size: 21px;
  font-weight: 700;
  letter-spacing: -0.3px;
}

.title-block p {
  margin: 4px 0 0;
  font-size: 13px;
  color: var(--muted);
}

.topbar-right {
  display: flex;
  align-items: center;
  gap: 16px;
}

.live-pill {
  display: flex;
  align-items: center;
  gap: 7px;
  padding: 7px 12px;
  border-radius: 999px;
  background: #e8fbf2;
  color: #0f9f5f;
  font-size: 12px;
  font-weight: 500;
  white-space: nowrap;
}

.guide-btn {
  border-radius: 999px;
  border-color: #dbe4f7;
  color: #3559d6;
  background: #fff;
  font-size: 12px;
  padding: 8px 12px;
}

.guide-btn:hover {
  border-color: #9db4ff;
  color: #2f56c8;
  background: #f5f8ff;
}

.guide-body {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.guide-intro {
  margin: 0 0 4px;
  color: #667085;
  font-size: 13px;
}

.guide-step {
  display: flex;
  gap: 12px;
  align-items: flex-start;
  padding: 13px 14px;
  border: 1px solid #e7ecf5;
  border-radius: 12px;
  cursor: pointer;
  transition: all 0.15s ease;
}

.guide-step:hover {
  border-color: #b8c9ff;
  background: #f8faff;
}

.guide-step b {
  display: grid;
  place-items: center;
  width: 24px;
  height: 24px;
  border-radius: 50%;
  background: #eef3ff;
  color: #3559d6;
  font-size: 12px;
  flex-shrink: 0;
}

.guide-step div {
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.guide-step strong {
  font-size: 13px;
  color: #1d2939;
}

.guide-step span {
  font-size: 12px;
  color: #667085;
  line-height: 1.5;
}

.guide-accounts {
  margin-top: 10px;
  padding: 14px;
  background: #f8faff;
  border-radius: 12px;
  display: flex;
  flex-direction: column;
  gap: 6px;
  font-size: 12px;
  color: #667085;
}

.guide-accounts code {
  font-family: 'JetBrains Mono', Consolas, monospace;
  color: #344054;
}

.dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #12b76a;
  box-shadow: 0 0 0 3px rgba(18, 183, 106, 0.18);
  animation: pulse 1.8s infinite;
}

@keyframes pulse {
  0%, 100% { box-shadow: 0 0 0 3px rgba(18, 183, 106, 0.18); }
  50% { box-shadow: 0 0 0 6px rgba(18, 183, 106, 0.06); }
}

.user-chip {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 10px 6px 6px;
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 999px;
  cursor: pointer;
  font-size: 13px;
  color: #344054;
}

.content {
  padding: 8px 30px 34px;
}

.page-enter-active,
.page-leave-active {
  transition: opacity 0.18s ease, transform 0.18s ease;
}

.page-enter-from {
  opacity: 0;
  transform: translateY(6px);
}

.page-leave-to {
  opacity: 0;
}

@media (max-width: 900px) {
  .sidebar {
    width: 76px;
    padding: 18px 8px;
  }
  .brand-text,
  .menu-label,
  .mini-info,
  .side-menu :deep(.el-menu-item span) {
    display: none;
  }
  .brand {
    justify-content: center;
    padding-bottom: 18px;
  }
  .main {
    margin-left: 76px;
  }
  .topbar {
    padding: 14px 18px;
  }
  .content {
    padding: 6px 16px 24px;
  }
  .live-pill {
    display: none;
  }
  .guide-btn span {
    display: none;
  }
}
</style>
