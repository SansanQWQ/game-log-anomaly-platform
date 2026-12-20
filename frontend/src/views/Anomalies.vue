<template>
  <div class="anomalies-page fade-up">
    <div class="mini-stats">
      <div class="mini-card">
        <span class="mini-label">异常总数</span>
        <strong>{{ stats.total }}</strong>
      </div>
      <div class="mini-card danger">
        <span class="mini-label">待处理</span>
        <strong>{{ stats.open }}</strong>
      </div>
      <div class="mini-card warning">
        <span class="mini-label">已确认</span>
        <strong>{{ stats.acknowledged }}</strong>
      </div>
      <div class="mini-card success">
        <span class="mini-label">已解决</span>
        <strong>{{ stats.resolved }}</strong>
      </div>
      <div class="mini-card critical">
        <span class="mini-label">严重待处理</span>
        <strong>{{ stats.critical }}</strong>
      </div>
    </div>

    <div class="process-tip">
      <strong>处理流程</strong>
      <span>待处理 → 确认（开始处理）→ 解决（问题恢复）</span>
    </div>

    <div class="page-card">
      <div class="page-toolbar" style="padding: 18px 20px 0">
        <div class="filter-row">
          <el-select v-model="filters.status" placeholder="全部状态" clearable style="width: 130px" @change="handleSearch">
            <el-option label="待处理" value="OPEN" />
            <el-option label="已确认" value="ACKNOWLEDGED" />
            <el-option label="已解决" value="RESOLVED" />
          </el-select>
          <el-select v-model="filters.severity" placeholder="全部级别" clearable style="width: 130px" @change="handleSearch">
            <el-option label="严重" value="CRITICAL" />
            <el-option label="警告" value="WARNING" />
            <el-option label="提示" value="INFO" />
          </el-select>
          <el-select v-model="filters.serverId" placeholder="全部服务器" clearable style="width: 170px" @change="handleSearch">
            <el-option v-for="server in servers" :key="server.id" :label="server.name" :value="server.id" />
          </el-select>
          <el-button :icon="RefreshLeft" @click="resetFilters">重置</el-button>
        </div>
        <el-button v-if="canHandle" type="primary" :icon="Aim" :loading="detecting" @click="runDetection">
          立即检测
        </el-button>
      </div>

      <div class="table-wrap" style="padding-top: 14px">
        <el-table v-loading="loading" :data="anomalies" stripe>
          <el-table-column prop="detectedAt" label="检测时间" width="165">
            <template #default="{ row }">
              <span class="mono time">{{ row.detectedAt }}</span>
            </template>
          </el-table-column>
          <el-table-column label="异常" min-width="250">
            <template #default="{ row }">
              <div class="anomaly-title">{{ row.title }}</div>
              <div class="anomaly-sub">{{ row.ruleName }} · {{ row.serverName }}</div>
            </template>
          </el-table-column>
          <el-table-column label="类型" width="112">
            <template #default="{ row }">
              <el-tag size="small" :type="ruleTypeMeta(row.type).type" effect="plain">
                {{ ruleTypeMeta(row.type).label }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="级别" width="92">
            <template #default="{ row }">
              <el-tag size="small" :type="severityMeta(row.severity).type" :effect="severityMeta(row.severity).effect || 'light'">
                {{ severityMeta(row.severity).label }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="指标 / 阈值" width="120" align="center">
            <template #default="{ row }">
              <span class="metric">{{ row.metricValue }}</span>
              <span class="muted"> / {{ row.threshold }}</span>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-tag size="small" :type="statusMeta(row.status).type">
                {{ statusMeta(row.status).label }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="handledBy" label="处理人" width="100">
            <template #default="{ row }">{{ row.handledBy || '-' }}</template>
          </el-table-column>
          <el-table-column label="操作" width="150" align="center" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="openDetail(row)">详情</el-button>
              <el-button
                v-if="canHandle && row.status !== 'RESOLVED'"
                link
                type="primary"
                @click="openHandle(row)"
              >
                处理
              </el-button>
            </template>
          </el-table-column>
          <template #empty>
            <el-empty description="暂无异常记录" :image-size="80" />
          </template>
        </el-table>
      </div>

      <div class="pagination-row">
        <el-pagination
          v-model:current-page="page"
          v-model:page-size="size"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next, jumper"
          background
          @current-change="loadAnomalies"
          @size-change="handleSizeChange"
        />
      </div>
    </div>

    <el-dialog v-model="detailVisible" title="异常详情" width="560px">
      <template v-if="currentAnomaly">
        <div class="detail-head">
          <el-tag :type="severityMeta(currentAnomaly.severity).type" :effect="severityMeta(currentAnomaly.severity).effect || 'light'">
            {{ severityMeta(currentAnomaly.severity).label }}
          </el-tag>
          <el-tag type="info">{{ ruleTypeMeta(currentAnomaly.type).label }}</el-tag>
          <el-tag :type="statusMeta(currentAnomaly.status).type">{{ statusMeta(currentAnomaly.status).label }}</el-tag>
        </div>
        <h3 class="detail-title">{{ currentAnomaly.title }}</h3>
        <p v-if="friendlyAnomalyText(currentAnomaly)" class="friendly-text">
          {{ friendlyAnomalyText(currentAnomaly) }}
        </p>
        <p class="detail-desc">{{ currentAnomaly.description }}</p>
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="服务器">{{ currentAnomaly.serverName }}</el-descriptions-item>
          <el-descriptions-item label="规则">{{ currentAnomaly.ruleName }}</el-descriptions-item>
          <el-descriptions-item label="指标值">{{ currentAnomaly.metricValue }}</el-descriptions-item>
          <el-descriptions-item label="阈值">{{ currentAnomaly.threshold }}</el-descriptions-item>
          <el-descriptions-item label="检测时间" :span="2">{{ currentAnomaly.detectedAt }}</el-descriptions-item>
          <el-descriptions-item label="处理时间">{{ currentAnomaly.handledAt || '-' }}</el-descriptions-item>
          <el-descriptions-item label="处理人">{{ currentAnomaly.handledBy || '-' }}</el-descriptions-item>
        </el-descriptions>
      </template>
    </el-dialog>

    <el-dialog v-model="handleVisible" title="处理异常" width="480px" destroy-on-close>
      <div v-if="currentAnomaly" class="handle-body">
        <el-alert
          :title="currentAnomaly.title"
          :description="currentAnomaly.description"
          type="warning"
          :closable="false"
          show-icon
        />
        <div class="handle-hint">确认 = 我正在处理；解决 = 问题已经恢复。处理人和时间会自动记录。</div>
        <el-radio-group v-model="handleStatus" class="handle-options">
          <el-radio value="ACKNOWLEDGED" border>确认异常（处理中）</el-radio>
          <el-radio value="RESOLVED" border>标记为已解决</el-radio>
        </el-radio-group>
      </div>
      <template #footer>
        <el-button @click="handleVisible = false">取消</el-button>
        <el-button type="primary" :loading="handling" @click="submitHandle">提交</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Aim, RefreshLeft } from '@element-plus/icons-vue'
import { detectAnomalies, getAnomalyStats, handleAnomaly, queryAnomalies } from '../api/anomalies'
import { listServers } from '../api/servers'
import { can } from '../utils/auth'
import { friendlyAnomalyText, ruleTypeMeta, severityMeta, statusMeta } from '../utils/format'

const canHandle = can('anomaly:handle')

const anomalies = ref([])
const servers = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const loading = ref(false)
const detecting = ref(false)

const stats = reactive({
  total: 0,
  open: 0,
  acknowledged: 0,
  resolved: 0,
  critical: 0
})

const filters = reactive({
  status: '',
  severity: '',
  serverId: null
})

const detailVisible = ref(false)
const currentAnomaly = ref(null)

const handleVisible = ref(false)
const handling = ref(false)
const handleStatus = ref('ACKNOWLEDGED')

async function loadAnomalies() {
  loading.value = true
  try {
    const params = { page: page.value, size: size.value }
    if (filters.status) params.status = filters.status
    if (filters.severity) params.severity = filters.severity
    if (filters.serverId) params.serverId = filters.serverId
    const res = await queryAnomalies(params)
    anomalies.value = res.data?.list || []
    total.value = res.data?.total || 0
  } catch (error) {
    ElMessage.error(error.message || '加载异常列表失败')
  } finally {
    loading.value = false
  }
}

async function loadStats() {
  try {
    const res = await getAnomalyStats()
    Object.assign(stats, res.data)
  } catch (error) {
    // 统计失败不阻塞列表
  }
}

async function loadServers() {
  try {
    const res = await listServers()
    servers.value = res.data || []
  } catch (error) {
    // 忽略
  }
}

function handleSearch() {
  page.value = 1
  loadAnomalies()
}

function resetFilters() {
  filters.status = ''
  filters.severity = ''
  filters.serverId = null
  page.value = 1
  loadAnomalies()
}

function handleSizeChange() {
  page.value = 1
  loadAnomalies()
}

function openDetail(row) {
  currentAnomaly.value = row
  detailVisible.value = true
}

function openHandle(row) {
  currentAnomaly.value = row
  handleStatus.value = row.status === 'ACKNOWLEDGED' ? 'RESOLVED' : 'ACKNOWLEDGED'
  handleVisible.value = true
}

async function submitHandle() {
  if (!currentAnomaly.value) return
  handling.value = true
  try {
    await handleAnomaly(currentAnomaly.value.id, handleStatus.value)
    ElMessage.success(handleStatus.value === 'RESOLVED' ? '异常已解决' : '异常已确认')
    handleVisible.value = false
    await Promise.all([loadAnomalies(), loadStats()])
  } catch (error) {
    ElMessage.error(error.message || '处理失败')
  } finally {
    handling.value = false
  }
}

async function runDetection() {
  detecting.value = true
  try {
    const res = await detectAnomalies()
    const created = res.data?.created ?? 0
    if (created > 0) {
      ElMessage.warning(`检测完成，新增 ${created} 条异常`)
    } else {
      ElMessage.success('检测完成，未发现新的异常')
    }
    await Promise.all([loadAnomalies(), loadStats()])
  } catch (error) {
    ElMessage.error(error.message || '检测失败')
  } finally {
    detecting.value = false
  }
}

onMounted(async () => {
  await Promise.all([loadServers(), loadAnomalies(), loadStats()])
})
</script>

<style scoped>
.mini-stats {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 12px;
  margin-bottom: 16px;
}

.process-tip {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 16px;
  padding: 10px 14px;
  background: #f8faff;
  border: 1px solid #e7ecf5;
  border-radius: 10px;
  font-size: 12px;
  color: #667085;
}

.process-tip strong {
  color: #3559d6;
  font-weight: 600;
}

.mini-card {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding: 15px 18px;
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 14px;
  box-shadow: var(--shadow);
}

.mini-label {
  font-size: 12px;
  color: var(--muted);
}

.mini-card strong {
  font-size: 24px;
  line-height: 1;
  color: #1d2939;
}

.mini-card.danger strong { color: var(--danger); }
.mini-card.warning strong { color: var(--warning); }
.mini-card.success strong { color: var(--success); }
.mini-card.critical {
  background: linear-gradient(135deg, #fff5f5, #ffeceb);
  border-color: #ffd5d2;
}
.mini-card.critical strong { color: #b42318; }

.anomaly-title {
  font-size: 13px;
  font-weight: 600;
  color: #1d2939;
}

.anomaly-sub {
  margin-top: 3px;
  font-size: 11px;
  color: #98a2b3;
}

.time {
  font-size: 12px;
  color: #475467;
}

.metric {
  font-weight: 700;
  color: #b42318;
}

.detail-head {
  display: flex;
  gap: 8px;
  margin-bottom: 12px;
}

.detail-title {
  margin: 0 0 8px;
  font-size: 17px;
}

.detail-desc {
  margin: 0 0 16px;
  padding: 12px 14px;
  background: #fff8f0;
  border: 1px solid #ffe6c7;
  border-radius: 10px;
  color: #7a4b0f;
  font-size: 13px;
  line-height: 1.7;
}

.friendly-text {
  margin: 0 0 10px;
  color: #344054;
  font-size: 13px;
  line-height: 1.7;
}

.handle-hint {
  font-size: 12px;
  color: #667085;
  line-height: 1.7;
}

.handle-body {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.handle-options {
  display: flex;
  flex-direction: column;
  gap: 10px;
  align-items: stretch;
}

.handle-options :deep(.el-radio) {
  margin-right: 0;
  height: 42px;
}

@media (max-width: 1200px) {
  .mini-stats {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}

@media (max-width: 700px) {
  .mini-stats {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>
