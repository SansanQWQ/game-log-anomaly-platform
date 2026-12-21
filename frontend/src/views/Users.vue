<template>
  <div class="users-page">
    <el-alert
      class="tip"
      type="info"
      :closable="false"
      show-icon
      title="管理员可以在这里修改其他用户的角色；系统至少保留一个管理员。"
    />

    <div class="page-card users-card">
      <el-table v-loading="loading" :data="users" stripe>
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="username" label="用户名" min-width="160" />
        <el-table-column prop="email" label="邮箱" min-width="220" />
        <el-table-column label="角色" width="200">
          <template #default="{ row }">
            <el-select
              :model-value="row.role"
              size="small"
              style="width: 150px"
              @change="(value) => changeRole(row, value)"
            >
              <el-option label="管理员" value="ADMIN" />
              <el-option label="分析师" value="ANALYST" />
              <el-option label="观察员" value="VIEWER" />
            </el-select>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { listUsers, updateUserRole } from '../api/users'

const users = ref([])
const loading = ref(false)

async function loadUsers() {
  loading.value = true
  try {
    const response = await listUsers()
    users.value = response.data || []
  } catch (error) {
    ElMessage.error(error.message || '加载用户失败')
  } finally {
    loading.value = false
  }
}

async function changeRole(row, role) {
  try {
    await updateUserRole(row.id, role)
    ElMessage.success(`已将 ${row.username} 的角色修改为 ${role}`)
    await loadUsers()
  } catch (error) {
    ElMessage.error(error.message || '修改角色失败')
    await loadUsers()
  }
}

onMounted(loadUsers)
</script>

<style scoped>
.users-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.users-card {
  padding: 18px;
}

.tip {
  border-radius: 10px;
}
</style>
