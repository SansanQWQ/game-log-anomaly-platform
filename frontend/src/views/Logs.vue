<template>
  <div class="logs-page fade-up">
    <div class="page-card">
      <div class="filter-panel">
        <div class="filter-row">
          <el-select
            v-model="filters.serverId"
            placeholder="全部服务器"
            clearable
            style="width: 140px"
          >
            <el-option
              v-for="server in servers"
              :key="server.id"
              :label="server.name"
              :value="server.id"
            />
          </el-select>
          <el-select v-model="filters.level" placeholder="全部级别" clearable style="width: 108px">
            <el-option v-for="level in LEVELS" :key="level" :label="level" :value="level" />
          </el-select>
          <el-input
            v-model="filters.keyword"
            placeholder="搜索日志内容"
            style="width: 195px"
            clearable
            :prefix-icon="Search"
            @keyup.enter="handleSearch"
          />
          <el-date-picker
            v-model="filters.timeRange"
            type="datetimerange"
            range-separator="至"
            start-placeholder="开始时间"
            end-placeholder="结束时间"
            value-format="YYYY-MM-DD HH:mm:ss"
            style="width: 270px"
          />
          <el-button :icon="Search" @click="handleSearch">查询</el-button>
          <el-button :icon="RefreshLeft" @click="resetFilters">重置</el-button>
          <el-button v-if="canWrite" type="primary" :icon="Plus" @click="openIngest">
            接入日志
          </el-button>
        </div>
      </div>

      <div class="table-wrap">
        <el-table v-loading="loading" :data="logs" stripe>
          <el-table-column prop="logTime" label="日志时间" width="165">
            <template #default="{ row }">
              <span class="mono time">{{ row.logTime }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="serverName" label="服务器" width="135" show-overflow-tooltip />
          <el-table-column label="级别" width="88">
            <template #default="{ row }">
              <LevelTag :level="row.level" />
            </template>
          </el-table-column>
          <el-table-column prop="logger" label="Logger" width="130" show-overflow-tooltip>
            <template #default="{ row }">
              <span class="mono muted">{{ row.logger || '-' }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="message" label="日志内容" min-width="320" show-overflow-tooltip>
            <template #default="{ row }">
              <span class="mono message">{{ row.message }}</span>
            </template>
          </el-table-column>
          <el-table-column label="玩家 / 链路" width="140">
            <template #default="{ row }">
              <div class="trace-cell">
                <span>{{ row.playerId || '-' }}</span>
                <span class="trace-id">{{ row.traceId || '' }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="120" align="center" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="openDetail(row)">详情</el-button>
              <el-button v-if="canDelete" link type="danger" @click="removeLog(row)">删除</el-button>
            </template>
          </el-table-column>
          <template #empty>
            <el-empty description="没有匹配的日志" :image-size="80" />
          </template>
        </el-table>
      </div>

      <div class="pagination-row">
        <el-pagination
          v-model:current-page="page"
          v-model:page-size="size"
          :total="total"
          :page-sizes="[10, 20, 50, 100]"
          layout="total, sizes, prev, pager, next, jumper"
          background
          @current-change="loadLogs"
          @size-change="handleSizeChange"
        />
      </div>
    </div>

    <el-drawer v-model="detailVisible" title="日志详情" size="520px">
      <div v-if="currentLog" class="detail">
        <div class="detail-tags">
          <LevelTag :level="currentLog.level" />
          <el-tag type="info" size="small">{{ currentLog.serverName }}</el-tag>
        </div>
        <el-alert
          v-if="messageTip"
          :title="messageTip"
          type="info"
          :closable="false"
          show-icon
        />
        <el-descriptions :column="1" border size="small">
          <el-descriptions-item label="日志 ID">{{ currentLog.id }}</el-descriptions-item>
          <el-descriptions-item label="日志时间">{{ currentLog.logTime }}</el-descriptions-item>
          <el-descriptions-item label="服务器">{{ currentLog.serverName }}（#{{ currentLog.serverId }}）</el-descriptions-item>
          <el-descriptions-item label="级别">{{ currentLog.level }}</el-descriptions-item>
          <el-descriptions-item label="Logger">{{ currentLog.logger || '-' }}</el-descriptions-item>
          <el-descriptions-item label="玩家 ID">{{ currentLog.playerId || '-' }}</el-descriptions-item>
          <el-descriptions-item label="Trace ID">
            <span class="mono">{{ currentLog.traceId || '-' }}</span>
          </el-descriptions-item>
        </el-descriptions>
        <div class="message-block">
          <div class="message-label">原始日志内容</div>
          <pre>{{ currentLog.message }}</pre>
        </div>
      </div>
    </el-drawer>

    <el-dialog v-model="ingestVisible" title="接入日志" width="600px" destroy-on-close>
      <el-form ref="ingestFormRef" :model="ingestForm" :rules="ingestRules" label-width="88px">
        <el-row :gutter="14">
          <el-col :span="12">
            <el-form-item label="服务器" prop="serverId">
              <el-select v-model="ingestForm.serverId" placeholder="选择服务器" style="width: 100%">
                <el-option
                  v-for="server in servers"
                  :key="server.id"
                  :label="server.name"
                  :value="server.id"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="级别" prop="level">
              <el-select v-model="ingestForm.level" style="width: 100%">
                <el-option v-for="level in LEVELS" :key="level" :label="level" :value="level" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="14">
          <el-col :span="12">
            <el-form-item label="Logger">
              <el-input v-model="ingestForm.logger" placeholder="GameServer" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="发生时间">
              <el-date-picker
                v-model="ingestForm.logTime"
                type="datetime"
                value-format="YYYY-MM-DD HH:mm:ss"
                placeholder="默认当前时间"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="14">
          <el-col :span="12">
            <el-form-item label="玩家 ID">
              <el-input v-model="ingestForm.playerId" placeholder="P100001" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="Trace ID">
              <el-input v-model="ingestForm.traceId" placeholder="trace-xxxx" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="日志内容" prop="message">
          <el-input
            v-model="ingestForm.message"
            type="textarea"
            :rows="4"
            placeholder="粘贴一条原始日志内容"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="ingestVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitIngest">提交</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, RefreshLeft, Search } from '@element-plus/icons-vue'
import LevelTag from '../components/LevelTag.vue'
import { deleteLog, ingestLog, queryLogs } from '../api/logs'
import { listServers } from '../api/servers'
import { can } from '../utils/auth'
import { logMessageTip } from '../utils/format'

const route = useRoute()
const LEVELS = ['DEBUG', 'INFO', 'WARN', 'ERROR', 'FATAL']
const canWrite = can('log:write')
const canDelete = can('log:delete')

const logs = ref([])
const servers = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const loading = ref(false)

const filters = reactive({
  serverId: null,
  level: '',
  keyword: '',
  timeRange: null
})

const detailVisible = ref(false)
const currentLog = ref(null)
const messageTip = computed(() => logMessageTip(currentLog.value?.message))

const ingestVisible = ref(false)
const saving = ref(false)
const ingestFormRef = ref(null)
const ingestForm = reactive({
  serverId: null,
  level: 'INFO',
  logger: 'GameServer',
  message: '',
  playerId: '',
  traceId: '',
  logTime: ''
})

const ingestRules = {
  serverId: [{ required: true, message: '请选择服务器', trigger: 'change' }],
  level: [{ required: true, message: '请选择级别', trigger: 'change' }],
  message: [{ required: true, message: '请输入日志内容', trigger: 'blur' }]
}

function buildParams() {
  const params = { page: page.value, size: size.value }
  if (filters.serverId) params.serverId = filters.serverId
  if (filters.level) params.level = filters.level
  if (filters.keyword) params.keyword = filters.keyword.trim()
  if (Array.isArray(filters.timeRange) && filters.timeRange.length === 2) {
    params.startTime = filters.timeRange[0]
    params.endTime = filters.timeRange[1]
  }
  return params
}

async function loadLogs() {
  loading.value = true
  try {
    const res = await queryLogs(buildParams())
    logs.value = res.data?.list || []
    total.value = res.data?.total || 0
  } catch (error) {
    ElMessage.error(error.message || '加载日志失败')
  } finally {
    loading.value = false
  }
}

async function loadServers() {
  try {
    const res = await listServers()
    servers.value = res.data || []
  } catch (error) {
    // 忽略，日志列表仍可使用
  }
}

function handleSearch() {
  page.value = 1
  loadLogs()
}

function resetFilters() {
  filters.serverId = null
  filters.level = ''
  filters.keyword = ''
  filters.timeRange = null
  page.value = 1
  loadLogs()
}

function handleSizeChange() {
  page.value = 1
  loadLogs()
}

function openDetail(row) {
  currentLog.value = row
  detailVisible.value = true
}

function formatNow() {
  const now = new Date()
  const pad = (value) => String(value).padStart(2, '0')
  return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())} `
    + `${pad(now.getHours())}:${pad(now.getMinutes())}:${pad(now.getSeconds())}`
}

function openIngest() {
  Object.assign(ingestForm, {
    serverId: filters.serverId || servers.value[0]?.id || null,
    level: 'INFO',
    logger: 'GameServer',
    message: '',
    playerId: '',
    traceId: '',
    logTime: formatNow()
  })
  ingestVisible.value = true
}

async function submitIngest() {
  if (!ingestFormRef.value) return
  try {
    await ingestFormRef.value.validate()
  } catch (e) {
    return
  }
  saving.value = true
  try {
    await ingestLog({
      serverId: ingestForm.serverId,
      level: ingestForm.level,
      logger: ingestForm.logger || null,
      message: ingestForm.message,
      logTime: ingestForm.logTime || null,
      playerId: ingestForm.playerId || null,
      traceId: ingestForm.traceId || null
    })
    ElMessage.success('日志已接入')
    ingestVisible.value = false
    page.value = 1
    await loadLogs()
  } catch (error) {
    ElMessage.error(error.message || '接入失败')
  } finally {
    saving.value = false
  }
}

async function removeLog(row) {
  try {
    await ElMessageBox.confirm(`确定删除日志 #${row.id} 吗？`, '删除确认', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
    await deleteLog(row.id)
    ElMessage.success('日志已删除')
    await loadLogs()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error.message || '删除失败')
    }
  }
}

onMounted(async () => {
  // 支持从看板的“看错误日志”直接带筛选条件进入
  if (route.query.level) {
    filters.level = String(route.query.level).toUpperCase()
  }
  await Promise.all([loadServers(), loadLogs()])
})
</script>

<style scoped>
.filter-panel {
  padding: 18px 20px 16px;
  border-bottom: 1px solid var(--line);
}

.time {
  font-size: 12px;
  color: #475467;
}

.message {
  font-size: 12px;
  color: #344054;
}

.trace-cell {
  display: flex;
  flex-direction: column;
  gap: 2px;
  font-size: 12px;
  color: #475467;
}

.trace-id {
  font-family: 'JetBrains Mono', Consolas, monospace;
  font-size: 10px;
  color: #98a2b3;
  overflow: hidden;
  text-overflow: ellipsis;
}

.detail {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.detail-tags {
  display: flex;
  gap: 8px;
}

.message-block {
  border: 1px solid var(--line);
  border-radius: 12px;
  overflow: hidden;
}

.message-label {
  padding: 9px 14px;
  background: #f8faff;
  border-bottom: 1px solid var(--line);
  font-size: 12px;
  color: #667085;
}

.message-block pre {
  margin: 0;
  padding: 14px;
  font-family: 'JetBrains Mono', Consolas, monospace;
  font-size: 12px;
  line-height: 1.7;
  color: #1d2939;
  white-space: pre-wrap;
  word-break: break-all;
  background: #fcfdff;
}
</style>
