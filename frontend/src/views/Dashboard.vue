<template>
  <div class="dashboard fade-up">
    <div class="hero-row">
      <div class="hero-copy">
        <div class="hero-badge"><span class="dot"></span> 实时监控</div>
        <h2>游戏服务器运行态势</h2>
        <p>
          共有 <strong>{{ summary.serverTotal }}</strong> 台服务器；今天采集
          <strong>{{ formatNumber(summary.logToday) }}</strong> 条日志，发现
          <strong class="danger-text">{{ summary.openAnomalies }}</strong> 条异常待处理。
        </p>
      </div>
      <div class="hero-actions">
        <el-button :icon="Refresh" :loading="loading" @click="loadAll">刷新</el-button>
        <el-button v-if="canHandle" :icon="Aim" :loading="detecting" @click="runDetection">
          运行检测
        </el-button>
        <el-button
          v-if="canHandle"
          type="primary"
          :icon="MagicStick"
          :loading="simulating"
          @click="simulateIncidentAction"
        >
          模拟一次故障
        </el-button>
      </div>
    </div>

    <div class="quick-steps">
      <span class="quick-label">演示三步</span>
      <el-button size="small" @click="goLogsError">1 看错误日志</el-button>
      <el-button v-if="canHandle" size="small" @click="simulateIncidentAction">2 模拟一次故障</el-button>
      <el-button size="small" @click="goAnomalies">3 处理异常</el-button>
      <span class="quick-tip">第一次演示按顺序点即可</span>
    </div>

    <div class="stat-grid">
      <StatCard
        title="在线服务器"
        :value="`${summary.serverOnline} / ${summary.serverTotal}`"
        suffix="台"
        icon="Monitor"
        tone="blue"
        hint="每 30 秒自动检测"
      />
      <StatCard
        title="今日采集日志"
        :value="summary.logToday"
        icon="Document"
        tone="purple"
        :hint="`历史累计 ${formatNumber(summary.logTotal)} 条`"
      />
      <StatCard
        title="今日错误日志"
        :value="summary.errorToday"
        icon="WarningFilled"
        tone="red"
        hint="包含错误和致命日志"
      />
      <StatCard
        title="待处理异常"
        :value="summary.openAnomalies"
        icon="BellFilled"
        tone="orange"
        :hint="`其中严重 ${summary.criticalAnomalies} 条`"
      />
    </div>

    <div class="chart-grid">
      <div class="page-card chart-card wide">
        <div class="section-title">
          <h3>日志数量趋势</h3>
          <span class="sub">近 24 小时 · 按小时统计</span>
        </div>
        <div ref="trendRef" class="chart"></div>
      </div>
      <div class="page-card chart-card">
        <div class="section-title">
          <h3>日志级别分布</h3>
          <span class="sub">近 24 小时</span>
        </div>
        <div ref="pieRef" class="chart"></div>
      </div>
    </div>

    <div class="chart-grid second">
      <div class="page-card chart-card">
        <div class="section-title">
          <h3>服务器日志量 TOP</h3>
          <span class="sub">近 24 小时</span>
        </div>
        <div ref="barRef" class="chart small"></div>
      </div>

      <div class="page-card recent-card">
        <div class="section-title">
          <h3>最新异常</h3>
          <el-link type="primary" :underline="false" @click="$router.push('/anomalies')">
            查看全部
          </el-link>
        </div>
        <div class="recent-list">
          <div
            v-for="item in recentAnomalies"
            :key="item.id"
            class="recent-item"
            @click="$router.push('/anomalies')"
          >
            <span class="sev-dot" :class="(item.severity || '').toLowerCase()"></span>
            <div class="recent-main">
              <div class="recent-title">{{ item.title }}</div>
              <div class="recent-meta">{{ item.detectedAt }} · {{ item.ruleName }}</div>
            </div>
            <el-tag size="small" :type="statusMeta(item.status).type">
              {{ statusMeta(item.status).label }}
            </el-tag>
          </div>
          <el-empty
            v-if="!recentAnomalies.length"
            description="暂无异常，系统运行平稳"
            :image-size="72"
          />
        </div>
      </div>
    </div>

    <el-dialog v-model="incidentVisible" title="模拟故障完成" width="480px">
      <div v-if="incidentResult">
        <el-alert
          :title="`系统新发现 ${incidentResult.created} 条异常`"
          type="warning"
          :closable="false"
          show-icon
        />
        <div class="incident-lines">
          <div v-for="item in incidentResult.anomalies" :key="item.id" class="incident-line">
            <span>{{ item.title }}</span>
            <el-tag size="small" :type="severityMeta(item.severity).type">
              {{ severityMeta(item.severity).label }}
            </el-tag>
          </div>
        </div>
        <p class="muted">这些异常已进入异常中心，等待确认和处理。</p>
      </div>
      <template #footer>
        <el-button @click="incidentVisible = false">留在看板</el-button>
        <el-button type="primary" @click="goAnomaliesFromDialog">去处理异常</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { nextTick, onMounted, onUnmounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Aim, MagicStick, Refresh } from '@element-plus/icons-vue'
import * as echarts from 'echarts'
import StatCard from '../components/StatCard.vue'
import { can } from '../utils/auth'
import { formatNumber, severityMeta, statusMeta } from '../utils/format'
import {
  getLevelDistribution,
  getRecentAnomalies,
  getSummary,
  getTopServers,
  getTrend
} from '../api/dashboard'
import { detectAnomalies } from '../api/anomalies'
import { simulateIncident } from '../api/simulator'

const router = useRouter()
const canHandle = can('anomaly:handle')

const loading = ref(false)
const detecting = ref(false)
const simulating = ref(false)
const incidentVisible = ref(false)
const incidentResult = ref(null)

const summary = reactive({
  serverTotal: 0,
  serverOnline: 0,
  logTotal: 0,
  logToday: 0,
  errorToday: 0,
  openAnomalies: 0,
  criticalAnomalies: 0,
  todayAnomalies: 0
})

const trend = ref([])
const levels = ref([])
const topServers = ref([])
const recentAnomalies = ref([])

const trendRef = ref(null)
const pieRef = ref(null)
const barRef = ref(null)

let trendChart = null
let pieChart = null
let barChart = null

const LEVEL_COLORS = {
  INFO: '#4f7cff',
  WARN: '#f79009',
  ERROR: '#f04438',
  FATAL: '#912018',
  DEBUG: '#98a2b3'
}

async function loadAll() {
  loading.value = true
  try {
    const [summaryRes, trendRes, levelRes, serverRes, recentRes] = await Promise.all([
      getSummary(),
      getTrend(24),
      getLevelDistribution(24),
      getTopServers(24, 6),
      getRecentAnomalies(6)
    ])
    Object.assign(summary, summaryRes.data)
    trend.value = trendRes.data || []
    levels.value = levelRes.data || []
    topServers.value = serverRes.data || []
    recentAnomalies.value = recentRes.data || []
    await nextTick()
    renderCharts()
  } catch (error) {
    ElMessage.error(error.message || '加载看板数据失败')
  } finally {
    loading.value = false
  }
}

function renderCharts() {
  if (!trendChart || !pieChart || !barChart) return

  const labels = trend.value.map((item) => item.time)
  const totals = trend.value.map((item) => item.total)
  const errors = trend.value.map((item) => item.error)

  trendChart.setOption(
    {
      color: ['#4f7cff', '#f04438'],
      tooltip: { trigger: 'axis', backgroundColor: '#101828', borderWidth: 0, textStyle: { color: '#fff', fontSize: 12 } },
      legend: { right: 4, top: 0, icon: 'roundRect', itemWidth: 10, itemHeight: 10, textStyle: { color: '#667085', fontSize: 12 } },
      grid: { left: 8, right: 12, top: 44, bottom: 8, containLabel: true },
      xAxis: {
        type: 'category',
        boundaryGap: false,
        data: labels,
        axisLine: { lineStyle: { color: '#e7ecf5' } },
        axisTick: { show: false },
        axisLabel: { color: '#98a2b3', fontSize: 11, interval: Math.max(0, Math.floor(labels.length / 8) - 1) }
      },
      yAxis: {
        type: 'value',
        splitLine: { lineStyle: { color: '#f2f5fb' } },
        axisLabel: { color: '#98a2b3', fontSize: 11 }
      },
      series: [
        {
          name: '日志总量',
          type: 'line',
          smooth: true,
          symbol: 'none',
          data: totals,
          lineStyle: { width: 2.5 },
          areaStyle: {
            color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
              { offset: 0, color: 'rgba(79,124,255,0.26)' },
              { offset: 1, color: 'rgba(79,124,255,0.01)' }
            ])
          }
        },
        {
          name: '错误 / 致命',
          type: 'line',
          smooth: true,
          symbol: 'none',
          data: errors,
          lineStyle: { width: 2 },
          areaStyle: {
            color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
              { offset: 0, color: 'rgba(240,68,56,0.2)' },
              { offset: 1, color: 'rgba(240,68,56,0.01)' }
            ])
          }
        }
      ]
    },
    true
  )

  const totalLogs = levels.value.reduce((sum, item) => sum + item.count, 0)
  pieChart.setOption(
    {
      tooltip: { trigger: 'item', formatter: '{b}: {c} 条 ({d}%)' },
      legend: { bottom: 0, icon: 'circle', itemWidth: 8, itemHeight: 8, textStyle: { color: '#667085', fontSize: 12 } },
      title: {
        text: formatNumber(totalLogs),
        subtext: '日志总量',
        left: 'center',
        top: '34%',
        textAlign: 'center',
        textStyle: { fontSize: 22, fontWeight: 700, color: '#101828' },
        subtextStyle: { fontSize: 11, color: '#98a2b3' }
      },
      series: [
        {
          type: 'pie',
          radius: ['48%', '68%'],
          center: ['50%', '43%'],
          avoidLabelOverlap: false,
          itemStyle: { borderColor: '#fff', borderWidth: 3, borderRadius: 6 },
          label: { show: false },
          data: levels.value.map((item) => ({
            name: item.level,
            value: item.count,
            itemStyle: { color: LEVEL_COLORS[item.level] || '#98a2b3' }
          }))
        }
      ]
    },
    true
  )

  const names = topServers.value.map((item) => item.serverName || `服务器 ${item.serverId}`).reverse()
  const values = topServers.value.map((item) => item.total).reverse()

  barChart.setOption(
    {
      tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
      grid: { left: 4, right: 18, top: 8, bottom: 4, containLabel: true },
      xAxis: {
        type: 'value',
        splitLine: { lineStyle: { color: '#f2f5fb' } },
        axisLabel: { color: '#98a2b3', fontSize: 11 }
      },
      yAxis: {
        type: 'category',
        data: names,
        axisTick: { show: false },
        axisLine: { show: false },
        axisLabel: { color: '#475467', fontSize: 11, width: 90, overflow: 'truncate' }
      },
      series: [
        {
          type: 'bar',
          data: values,
          barWidth: 14,
          itemStyle: {
            borderRadius: [0, 7, 7, 0],
            color: new echarts.graphic.LinearGradient(0, 0, 1, 0, [
              { offset: 0, color: '#9db4ff' },
              { offset: 1, color: '#4f7cff' }
            ])
          }
        }
      ]
    },
    true
  )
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
    await loadAll()
  } catch (error) {
    ElMessage.error(error.message || '检测失败')
  } finally {
    detecting.value = false
  }
}

async function simulateIncidentAction() {
  simulating.value = true
  try {
    const res = await simulateIncident()
    incidentResult.value = res.data
    incidentVisible.value = true
    await loadAll()
  } catch (error) {
    ElMessage.error(error.message || '模拟故障失败')
  } finally {
    simulating.value = false
  }
}

function goLogsError() {
  router.push({ path: '/logs', query: { level: 'ERROR' } })
}

function goAnomalies() {
  router.push('/anomalies')
}

function goAnomaliesFromDialog() {
  incidentVisible.value = false
  router.push('/anomalies')
}

function handleResize() {
  trendChart?.resize()
  pieChart?.resize()
  barChart?.resize()
}

onMounted(async () => {
  trendChart = echarts.init(trendRef.value)
  pieChart = echarts.init(pieRef.value)
  barChart = echarts.init(barRef.value)
  window.addEventListener('resize', handleResize)
  await loadAll()
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  trendChart?.dispose()
  pieChart?.dispose()
  barChart?.dispose()
})
</script>

<style scoped>
.hero-row {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 18px;
  margin-bottom: 18px;
}

.hero-badge {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 5px 10px;
  border-radius: 999px;
  background: #eef3ff;
  color: #3559d6;
  font-size: 11px;
  font-weight: 600;
  margin-bottom: 10px;
}

.hero-copy h2 {
  margin: 0 0 6px;
  font-size: 22px;
  letter-spacing: -0.5px;
}

.hero-copy p {
  margin: 0;
  color: var(--muted);
  font-size: 13px;
}

.hero-copy strong {
  color: #344054;
}

.danger-text {
  color: var(--danger) !important;
}

.hero-actions {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.quick-steps {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
  margin-bottom: 18px;
  padding: 12px 14px;
  background: #f8faff;
  border: 1px solid #e7ecf5;
  border-radius: 12px;
}

.quick-label {
  font-size: 12px;
  font-weight: 600;
  color: #3559d6;
  margin-right: 2px;
}

.quick-tip {
  font-size: 12px;
  color: #98a2b3;
  margin-left: auto;
}

.incident-lines {
  margin: 14px 0;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.incident-line {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: center;
  padding: 8px 10px;
  background: #f8faff;
  border-radius: 8px;
  font-size: 13px;
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.chart-grid {
  display: grid;
  grid-template-columns: 1.75fr 1fr;
  gap: 16px;
  margin-top: 18px;
}

.chart-grid.second {
  grid-template-columns: 1fr 1fr;
}

.chart-card {
  min-width: 0;
  padding-bottom: 8px;
}

.chart {
  height: 300px;
  width: 100%;
}

.chart.small {
  height: 270px;
}

.recent-list {
  padding: 0 14px 12px;
  max-height: 286px;
  overflow-y: auto;
}

.recent-item {
  display: flex;
  align-items: center;
  gap: 11px;
  padding: 11px 8px;
  border-radius: 10px;
  cursor: pointer;
  transition: background 0.15s ease;
}

.recent-item:hover {
  background: #f8faff;
}

.sev-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  flex-shrink: 0;
  background: #98a2b3;
}

.sev-dot.critical {
  background: #f04438;
  box-shadow: 0 0 0 3px rgba(240, 68, 56, 0.12);
}

.sev-dot.warning {
  background: #f79009;
  box-shadow: 0 0 0 3px rgba(247, 144, 9, 0.12);
}

.sev-dot.info {
  background: #4f7cff;
}

.recent-main {
  flex: 1;
  min-width: 0;
}

.recent-title {
  font-size: 13px;
  font-weight: 500;
  color: #1d2939;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.recent-meta {
  margin-top: 3px;
  font-size: 11px;
  color: #98a2b3;
}

@media (max-width: 1200px) {
  .stat-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .chart-grid,
  .chart-grid.second {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 700px) {
  .stat-grid {
    grid-template-columns: 1fr;
  }
  .hero-row {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
