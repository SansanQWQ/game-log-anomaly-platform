<template>
  <div class="rules-page fade-up">
    <el-alert
      class="rule-tip"
      type="info"
      :closable="false"
      show-icon
      title="系统每 30 秒检查一次规则。同一台服务器、同一规则 10 分钟内只报一次，避免重复打扰。"
    />

    <div class="page-card">
      <div class="page-toolbar" style="padding: 18px 20px 0">
        <div class="filter-row">
          <span class="muted summary-text">
            共 {{ rules.length }} 条规则，已启用 {{ enabledCount }} 条
          </span>
        </div>
        <el-button v-if="canWrite" type="primary" :icon="Plus" @click="openCreate">
          新增规则
        </el-button>
      </div>

      <div class="table-wrap" style="padding-top: 14px">
        <el-table v-loading="loading" :data="rules" stripe>
          <el-table-column label="规则" min-width="210">
            <template #default="{ row }">
              <div class="rule-name">{{ row.name }}</div>
              <div class="rule-desc">{{ row.description || '无描述' }}</div>
            </template>
          </el-table-column>
          <el-table-column label="类型" width="120">
            <template #default="{ row }">
              <el-tag size="small" :type="ruleTypeMeta(row.ruleType).type" effect="plain">
                {{ ruleTypeMeta(row.ruleType).label }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="检测条件" min-width="220">
            <template #default="{ row }">
              <span class="condition">{{ ruleCondition(row) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="统计窗口" width="110">
            <template #default="{ row }">{{ formatWindow(row.windowSeconds) }}</template>
          </el-table-column>
          <el-table-column label="严重级别" width="100">
            <template #default="{ row }">
              <el-tag size="small" :type="severityMeta(row.severity).type" :effect="severityMeta(row.severity).effect || 'light'">
                {{ severityMeta(row.severity).label }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="启用" width="90" align="center">
            <template #default="{ row }">
              <el-switch
                :model-value="row.enabled"
                :disabled="!canWrite"
                @change="(value) => toggleEnabled(row, value)"
              />
            </template>
          </el-table-column>
          <el-table-column label="操作" width="140" align="center" fixed="right">
            <template #default="{ row }">
              <template v-if="canWrite">
                <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
                <el-button link type="danger" @click="removeRule(row)">删除</el-button>
              </template>
              <span v-else class="muted">只读</span>
            </template>
          </el-table-column>
          <template #empty>
            <el-empty description="暂无检测规则" :image-size="80" />
          </template>
        </el-table>
      </div>
    </div>

    <el-dialog
      v-model="dialogVisible"
      :title="editingId ? '编辑规则' : '新增规则'"
      width="600px"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rulesForm" label-width="100px">
        <el-form-item label="规则名称" prop="name">
          <el-input v-model="form.name" placeholder="如：错误日志风暴" />
        </el-form-item>
        <el-row :gutter="14">
          <el-col :span="12">
            <el-form-item label="规则类型" prop="ruleType">
              <el-select v-model="form.ruleType" style="width: 100%" @change="onTypeChange">
                <el-option label="错误计数" value="ERROR_COUNT" />
                <el-option label="关键字匹配" value="KEYWORD" />
                <el-option label="日志量突增" value="LOG_RATE" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="严重级别" prop="severity">
              <el-select v-model="form.severity" style="width: 100%">
                <el-option label="严重" value="CRITICAL" />
                <el-option label="警告" value="WARNING" />
                <el-option label="提示" value="INFO" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <div class="rule-type-hint">{{ ruleTypeHint(form.ruleType) }}</div>

        <el-form-item v-if="form.ruleType === 'ERROR_COUNT'" label="日志级别" prop="levelFilter">
          <el-select v-model="form.levelFilter" style="width: 100%">
            <el-option v-for="level in LEVELS" :key="level" :label="level" :value="level" />
          </el-select>
        </el-form-item>

        <el-form-item v-if="form.ruleType === 'KEYWORD'" label="关键字" prop="keyword">
          <el-input v-model="form.keyword" placeholder="如：OutOfMemoryError" />
        </el-form-item>

        <el-row :gutter="14">
          <el-col :span="12">
            <el-form-item label="告警阈值" prop="threshold">
              <el-input-number v-model="form.threshold" :min="1" :max="100000" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="统计窗口" prop="windowSeconds">
              <el-input-number v-model="form.windowSeconds" :min="30" :max="86400" :step="30" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <div class="window-hint">统计窗口单位：秒（默认 300 秒 = 5 分钟）</div>

        <el-form-item label="启用">
          <el-switch v-model="form.enabled" />
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="form.description" type="textarea" :rows="3" placeholder="说明规则用途与处置建议" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveRule">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { createRule, deleteRule, listRules, updateRule } from '../api/rules'
import { can } from '../utils/auth'
import {
  formatWindow,
  ruleCondition,
  ruleTypeHint,
  ruleTypeMeta,
  severityMeta
} from '../utils/format'

const LEVELS = ['DEBUG', 'INFO', 'WARN', 'ERROR', 'FATAL']
const canWrite = can('rule:write')

const rules = ref([])
const loading = ref(false)

const dialogVisible = ref(false)
const editingId = ref(null)
const saving = ref(false)
const formRef = ref(null)

const form = reactive({
  name: '',
  ruleType: 'ERROR_COUNT',
  levelFilter: 'ERROR',
  keyword: '',
  threshold: 5,
  windowSeconds: 300,
  severity: 'CRITICAL',
  enabled: true,
  description: ''
})

const enabledCount = computed(() => rules.value.filter((item) => item.enabled).length)

const rulesForm = {
  name: [{ required: true, message: '请输入规则名称', trigger: 'blur' }],
  ruleType: [{ required: true, message: '请选择规则类型', trigger: 'change' }],
  levelFilter: [{ required: true, message: '请选择日志级别', trigger: 'change' }],
  threshold: [{ required: true, message: '请输入阈值', trigger: 'blur' }],
  windowSeconds: [{ required: true, message: '请输入统计窗口', trigger: 'blur' }],
  severity: [{ required: true, message: '请选择严重级别', trigger: 'change' }]
}

async function loadRules() {
  loading.value = true
  try {
    const res = await listRules()
    rules.value = res.data || []
  } catch (error) {
    ElMessage.error(error.message || '加载规则失败')
  } finally {
    loading.value = false
  }
}

function resetForm() {
  Object.assign(form, {
    name: '',
    ruleType: 'ERROR_COUNT',
    levelFilter: 'ERROR',
    keyword: '',
    threshold: 5,
    windowSeconds: 300,
    severity: 'CRITICAL',
    enabled: true,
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
    ruleType: row.ruleType,
    levelFilter: row.levelFilter || 'ERROR',
    keyword: row.keyword || '',
    threshold: row.threshold,
    windowSeconds: row.windowSeconds,
    severity: row.severity,
    enabled: !!row.enabled,
    description: row.description || ''
  })
  dialogVisible.value = true
}

function onTypeChange() {
  if (form.ruleType === 'ERROR_COUNT' && !form.levelFilter) {
    form.levelFilter = 'ERROR'
  }
}

function buildPayload() {
  return {
    name: form.name,
    ruleType: form.ruleType,
    levelFilter: form.ruleType === 'ERROR_COUNT' ? form.levelFilter : null,
    keyword: form.ruleType === 'KEYWORD' ? form.keyword : null,
    threshold: form.threshold,
    windowSeconds: form.windowSeconds,
    severity: form.severity,
    enabled: form.enabled,
    description: form.description
  }
}

async function saveRule() {
  if (!formRef.value) return
  try {
    await formRef.value.validate()
  } catch (e) {
    return
  }
  if (form.ruleType === 'KEYWORD' && !form.keyword.trim()) {
    ElMessage.warning('关键字规则必须填写关键字')
    return
  }

  saving.value = true
  try {
    if (editingId.value) {
      await updateRule(editingId.value, buildPayload())
      ElMessage.success('规则已更新')
    } else {
      await createRule(buildPayload())
      ElMessage.success('规则已创建')
    }
    dialogVisible.value = false
    await loadRules()
  } catch (error) {
    ElMessage.error(error.message || '保存失败')
  } finally {
    saving.value = false
  }
}

async function toggleEnabled(row, enabled) {
  try {
    await updateRule(row.id, {
      name: row.name,
      ruleType: row.ruleType,
      levelFilter: row.levelFilter,
      keyword: row.keyword,
      threshold: row.threshold,
      windowSeconds: row.windowSeconds,
      severity: row.severity,
      enabled,
      description: row.description
    })
    ElMessage.success(enabled ? '规则已启用' : '规则已停用')
  } catch (error) {
    ElMessage.error(error.message || '操作失败')
  } finally {
    await loadRules()
  }
}

async function removeRule(row) {
  try {
    await ElMessageBox.confirm(
      `确定删除规则「${row.name}」吗？已有异常记录不会被删除。`,
      '删除确认',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }
    )
    await deleteRule(row.id)
    ElMessage.success('规则已删除')
    await loadRules()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error.message || '删除失败')
    }
  }
}

onMounted(loadRules)
</script>

<style scoped>
.rule-tip {
  margin-bottom: 16px;
  border-radius: 12px;
}

.summary-text {
  font-size: 13px;
}

.rule-name {
  font-weight: 600;
  font-size: 13px;
  color: #1d2939;
}

.rule-desc {
  margin-top: 3px;
  font-size: 11px;
  color: #98a2b3;
}

.condition {
  font-size: 12px;
  color: #475467;
}

.window-hint {
  margin: -8px 0 16px 100px;
  font-size: 11px;
  color: #98a2b3;
}

.rule-type-hint {
  margin: -10px 0 16px 100px;
  font-size: 12px;
  color: #667085;
}
</style>
