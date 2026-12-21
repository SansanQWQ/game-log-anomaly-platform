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
        <div class="eyebrow">CREATE YOUR ACCOUNT</div>
        <h1>加入 GameLog Sentinel<br />开始可观测之旅</h1>
        <p>
          注册后即可接入游戏服务器日志、配置检测规则，并在异常中心完成
          “发现 → 确认 → 解决”的完整处置闭环。
        </p>
        <ul class="feature-list">
          <li><el-icon><Document /></el-icon> 日志检索与追踪</li>
          <li><el-icon><Histogram /></el-icon> 实时监控看板</li>
          <li><el-icon><Bell /></el-icon> 异常自动告警</li>
        </ul>
      </div>

      <div class="auth-foot">账号注册后默认角色为 ANALYST（分析师），可接入日志与处理异常</div>
    </section>

    <section class="form-panel">
      <div class="auth-card">
        <h2>创建账号</h2>
        <p class="sub">注册一个新的分析师账号</p>

        <el-form
          ref="formRef"
          :model="form"
          :rules="rules"
          label-position="top"
          @keyup.enter="handleRegister"
        >
          <el-form-item label="用户名" prop="username">
            <el-input
              v-model="form.username"
              size="large"
              placeholder="3~20 个字符"
              :prefix-icon="User"
              clearable
            />
          </el-form-item>
          <el-form-item label="邮箱（可选）" prop="email">
            <el-input
              v-model="form.email"
              size="large"
              placeholder="用于接收告警通知"
              :prefix-icon="Message"
              clearable
            />
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input
              v-model="form.password"
              size="large"
              type="password"
              placeholder="6~20 个字符，必须包含字母和数字"
              :prefix-icon="Lock"
              show-password
            />
          </el-form-item>
          <el-form-item label="确认密码" prop="confirmPassword">
            <el-input
              v-model="form.confirmPassword"
              size="large"
              type="password"
              placeholder="请再次输入密码"
              :prefix-icon="Lock"
              show-password
            />
          </el-form-item>
          <el-button class="submit-btn" type="primary" :loading="loading" @click="handleRegister">
            注 册
          </el-button>
        </el-form>

        <div class="auth-switch">
          已有账号？
          <el-link type="primary" :underline="false" @click="goLogin">返回登录</el-link>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock, Message } from '@element-plus/icons-vue'
import { register } from '../api/auth'

const router = useRouter()
const formRef = ref(null)
const loading = ref(false)

const form = reactive({
  username: '',
  email: '',
  password: '',
  confirmPassword: ''
})

function validateConfirm(rule, value, callback) {
  if (!value) {
    callback(new Error('请再次输入密码'))
  } else if (value !== form.password) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

const rules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 3, max: 20, message: '用户名长度在 3~20 个字符', trigger: 'blur' }
  ],
  email: [{ type: 'email', message: '邮箱格式不正确', trigger: 'blur' }],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 20, message: '密码长度在 6~20 个字符', trigger: 'blur' },
    { pattern: /^(?=.*[A-Za-z])(?=.*\d).+$/, message: '密码必须同时包含字母和数字', trigger: 'blur' }
  ],
  confirmPassword: [{ required: true, validator: validateConfirm, trigger: 'blur' }]
}

async function handleRegister() {
  if (!formRef.value) return
  try {
    await formRef.value.validate()
  } catch (e) {
    return
  }

  loading.value = true
  try {
    await register({
      username: form.username,
      password: form.password,
      email: form.email || null
    })
    ElMessage.success('注册成功，请登录')
    router.push('/login')
  } catch (error) {
    ElMessage.error(error.message || '注册失败')
  } finally {
    loading.value = false
  }
}

function goLogin() {
  router.push('/login')
}
</script>
