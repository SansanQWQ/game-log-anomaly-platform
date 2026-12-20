<template>
  <div class="auth-page">
    <section class="brand-panel">
      <div class="auth-brand">
        <div class="auth-mark">GL</div>
        <div>
          <strong>GameLog</strong>
          <span>SENTINEL</span>
        </div>
      </div>

      <div class="auth-hero">
        <div class="eyebrow">GAME SERVER OBSERVABILITY</div>
        <h1>让每一条游戏日志<br />都变成可行动的洞察</h1>
        <p>
          面向游戏服务器的日志采集、实时异常检测与处置闭环平台。
          统一接入多区服日志，按规则自动发现错误风暴、内存溢出与连接超时。
        </p>
        <ul class="feature-list">
          <li><el-icon><Connection /></el-icon> 多节点日志采集</li>
          <li><el-icon><Cpu /></el-icon> 规则化异常检测</li>
          <li><el-icon><CircleCheck /></el-icon> 异常处置闭环</li>
        </ul>

        <div class="terminal">
          <div class="terminal-bar">
            <span></span><span></span><span></span>
            <em>log-stream / 艾欧尼亚-01</em>
          </div>
          <div v-for="line in terminalLines" :key="line.text" class="terminal-line">
            <span class="lv" :class="line.level">{{ line.level.toUpperCase() }}</span>
            <span class="msg">{{ line.text }}</span>
          </div>
        </div>
      </div>

      <div class="auth-foot">工业互联网应用系统后端技术 · 游戏服务器日志采集与异常分析系统</div>
    </section>

    <section class="form-panel">
      <div class="auth-card">
        <h2>欢迎回来</h2>
        <p class="sub">登录后即可查看游戏日志和异常</p>

        <el-form
          ref="formRef"
          :model="form"
          :rules="rules"
          label-position="top"
          @keyup.enter="handleLogin"
        >
          <el-form-item label="用户名" prop="username">
            <el-input
              v-model="form.username"
              size="large"
              placeholder="请输入用户名"
              :prefix-icon="User"
              clearable
            />
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input
              v-model="form.password"
              size="large"
              type="password"
              placeholder="请输入密码"
              :prefix-icon="Lock"
              show-password
              clearable
            />
          </el-form-item>
          <el-button
            class="submit-btn"
            type="primary"
            :loading="loading"
            @click="handleLogin"
          >
            登 录
          </el-button>
        </el-form>

        <div class="demo-box">
          <span>演示账号（点击自动填充）</span>
          <div class="chips">
            <button class="chip" @click="fillAccount('admin', 'admin123')">admin / admin123</button>
            <button class="chip" @click="fillAccount('analyst', 'analyst123')">analyst / analyst123</button>
            <button class="chip" @click="fillAccount('viewer', 'viewer123')">viewer / viewer123</button>
          </div>
          <p class="demo-note">admin 管理员 · analyst 分析师 · viewer 只能查看</p>
        </div>

        <div class="auth-switch">
          还没有账号？
          <el-link type="primary" :underline="false" @click="goRegister">立即注册</el-link>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock } from '@element-plus/icons-vue'
import { login } from '../api/auth'
import { setAuth } from '../utils/auth'

const router = useRouter()
const route = useRoute()

const formRef = ref(null)
const loading = ref(false)

const form = reactive({
  username: '',
  password: ''
})

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码长度不能少于 6 位', trigger: 'blur' }
  ]
}

const terminalLines = [
  { level: 'info', text: '玩家登录成功 account=player_1024 channel=WeChat' },
  { level: 'warn', text: '网络抖动检测 latency=320ms playerId=P100231' },
  { level: 'error', text: 'java.lang.OutOfMemoryError: Java heap space' },
  { level: 'engine', text: '检测到 4 条新异常，已进入待处理队列' }
]

function fillAccount(username, password) {
  form.username = username
  form.password = password
}

async function handleLogin() {
  if (!formRef.value) return
  try {
    await formRef.value.validate()
  } catch (e) {
    return
  }

  loading.value = true
  try {
    const res = await login({ username: form.username, password: form.password })
    setAuth(res.data.token, res.data.user)
    ElMessage.success('登录成功')
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : '/dashboard'
    router.push(redirect)
  } catch (error) {
    ElMessage.error(error.message || '登录失败')
  } finally {
    loading.value = false
  }
}

function goRegister() {
  router.push('/register')
}
</script>
