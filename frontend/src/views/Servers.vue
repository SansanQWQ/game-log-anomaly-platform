<template>
  <div class="servers-page fade-up">
    <div class="page-card">
      <div class="page-toolbar" style="padding: 18px 20px 0">
        <div class="filter-row">
          <el-input
            v-model="keyword"
            placeholder="搜索服务器名称 / 游戏 / 主机"
            style="width: 260px"
            clearable
            :prefix-icon="Search"
            @keyup.enter="loadServers"
            @clear="loadServers"
          />
          <el-select v-model="statusFilter" placeholder="全部状态" clearable style="width: 130px" @change="loadServers">
            <el-option label="在线" value="ONLINE" />
            <el-option label="离线" value="OFFLINE" />
            <el-option label="维护中" value="MAINTENANCE" />
          </el-select>
          <el-button :icon="Search" @click="loadServers">查询</el-button>
          <el-button :icon="RefreshLeft" @click="resetFilters">重置</el-button>
        </div>
        <el-button v-if="canWrite" type="primary" :icon="Plus" @click="openCreate">新增服务器</el-button>
      </div>

      <div class="table-wrap" style="padding-top: 16px">
        <el-table v-loading="loading" :data="servers" stripe>
          <el-table-column label="服务器" min-width="180">
            <template #default="{ row }">
              <div class="server-cell">
                <div class="server-avatar">{{ row.name.slice(0, 1) }}</div>
                <div>
                  <div class="server-name">{{ row.name }}</div>
                  <div class="server-game">{{ row.gameName }}</div>
                </div>
              </div>
            </template>
          </el-table-column>
          <el-table-column prop="region" label="区域" width="90" />
          <el-table-column label="接入地址" min-width="150">
            <template #default="{ row }">
              <span class="mono address">{{ row.host }}:{{ row.port }}</span>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="150">
            <template #default="{ row }">
              <el-select
                v-if="canWrite"
                :model-value="row.status"
                size="small"
                style="width: 112px"
                @change="(value) => changeStatus(row, value)"
              >
                <el-option label="在线" value="ONLINE" />
                <el-option label="离线" value="OFFLINE" />
                <el-option label="维护中" value="MAINTENANCE" />
              </el-select>
              <el-tag v-else :type="serverStatusMeta(row.status).type" size="small">
                {{ serverStatusMeta(row.status).label }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="description" label="描述" min-width="220" show-overflow-tooltip />
          <el-table-column label="操作" width="150" align="center" fixed="right">
            <template #default="{ row }">
              <template v-if="canWrite">
                <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
                <el-button link type="danger" @click="removeServer(row)">删除</el-button>
              </template>
              <span v-else class="muted">只读</span>
            </template>
          </el-table-column>
          <template #empty>
            <el-empty description="暂无服务器，请先新增节点" :image-size="80" />
          </template>
        </el-table>
      </div>
    </div>

    <el-dialog
      v-model="dialogVisible"
      :title="editingId ? '编辑服务器' : '新增服务器'"
      width="560px"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-row :gutter="14">
          <el-col :span="12">
            <el-form-item label="服务器名称" prop="name">
              <el-input v-model="form.name" placeholder="如：艾欧尼亚-01" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="所属游戏" prop="gameName">
              <el-input v-model="form.gameName" placeholder="如：英雄联盟" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="14">
          <el-col :span="12">
            <el-form-item label="主机地址" prop="host">
              <el-input v-model="form.host" placeholder="10.20.1.11" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="端口" prop="port">
              <el-input-number v-model="form.port" :min="1" :max="65535" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="14">
          <el-col :span="12">
            <el-form-item label="区域">
              <el-input v-model="form.region" placeholder="华东 / 华北 ..." />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态">
              <el-select v-model="form.status" style="width: 100%">
                <el-option label="在线" value="ONLINE" />
                <el-option label="离线" value="OFFLINE" />
                <el-option label="维护中" value="MAINTENANCE" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="描述">
          <el-input v-model="form.description" type="textarea" :rows="3" placeholder="节点用途、承载业务等" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveServer">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, RefreshLeft, Search } from '@element-plus/icons-vue'
import {
  createServer,
  deleteServer,
  listServers,
  updateServer,
  updateServerStatus
} from '../api/servers'
import { can } from '../utils/auth'
import { serverStatusMeta } from '../utils/format'

const canWrite = can('server:write')

const servers = ref([])
const keyword = ref('')
const statusFilter = ref('')
const loading = ref(false)

const dialogVisible = ref(false)
const editingId = ref(null)
const saving = ref(false)
const formRef = ref(null)

const form = reactive({
  name: '',
  gameName: '',
  host: '',
  port: 7001,
  region: '',
  status: 'ONLINE',
  description: ''
})

const rules = {
  name: [{ required: true, message: '请输入服务器名称', trigger: 'blur' }],
  gameName: [{ required: true, message: '请输入所属游戏', trigger: 'blur' }],
  host: [{ required: true, message: '请输入主机地址', trigger: 'blur' }],
  port: [{ required: true, message: '请输入端口', trigger: 'blur' }]
}

async function loadServers() {
  loading.value = true
  try {
    const res = await listServers({
      keyword: keyword.value || undefined,
      status: statusFilter.value || undefined
    })
    servers.value = res.data || []
  } catch (error) {
    ElMessage.error(error.message || '加载服务器失败')
  } finally {
    loading.value = false
  }
}

function resetFilters() {
  keyword.value = ''
  statusFilter.value = ''
  loadServers()
}

function resetForm() {
  Object.assign(form, {
    name: '',
    gameName: '',
    host: '',
    port: 7001,
    region: '',
    status: 'ONLINE',
    description: ''
  })
}

function openCreate() {
  editingId.value = null
  resetForm()
  dialogVisible.value = true
}

function openEdit(row) {
  editingId.value = row.id
  Object.assign(form, {
    name: row.name,
    gameName: row.gameName,
    host: row.host,
    port: row.port,
    region: row.region || '',
    status: row.status,
    description: row.description || ''
  })
  dialogVisible.value = true
}

async function saveServer() {
  if (!formRef.value) return
  try {
    await formRef.value.validate()
  } catch (e) {
    return
  }
  saving.value = true
  try {
    if (editingId.value) {
      await updateServer(editingId.value, { ...form })
      ElMessage.success('服务器已更新')
    } else {
      await createServer({ ...form })
      ElMessage.success('服务器已创建')
    }
    dialogVisible.value = false
    await loadServers()
  } catch (error) {
    ElMessage.error(error.message || '保存失败')
  } finally {
    saving.value = false
  }
}

async function changeStatus(row, status) {
  try {
    await updateServerStatus(row.id, status)
    ElMessage.success('状态已更新')
    await loadServers()
  } catch (error) {
    ElMessage.error(error.message || '状态更新失败')
  }
}

async function removeServer(row) {
  try {
    await ElMessageBox.confirm(
      `确定删除服务器「${row.name}」吗？该操作不可恢复。`,
      '删除确认',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }
    )
    await deleteServer(row.id)
    ElMessage.success('服务器已删除')
    await loadServers()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error.message || '删除失败')
    }
  }
}

onMounted(loadServers)
</script>

<style scoped>
.server-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}

.server-avatar {
  display: grid;
  place-items: center;
  width: 34px;
  height: 34px;
  border-radius: 9px;
  background: linear-gradient(135deg, #eef3ff, #dbe6ff);
  color: #3559d6;
  font-weight: 700;
  font-size: 14px;
  flex-shrink: 0;
}

.server-name {
  font-weight: 600;
  color: #1d2939;
  font-size: 13px;
}

.server-game {
  font-size: 11px;
  color: #98a2b3;
  margin-top: 2px;
}

.address {
  font-size: 12px;
  color: #475467;
}
</style>
