const LEVEL_META = {
  DEBUG: { label: 'DEBUG', type: 'info' },
  INFO: { label: 'INFO', type: 'primary' },
  WARN: { label: 'WARN', type: 'warning' },
  ERROR: { label: 'ERROR', type: 'danger' },
  FATAL: { label: 'FATAL', type: 'danger', effect: 'dark' }
}

const SEVERITY_META = {
  INFO: { label: '提示', type: 'info' },
  WARNING: { label: '警告', type: 'warning' },
  CRITICAL: { label: '严重', type: 'danger', effect: 'dark' }
}

const STATUS_META = {
  OPEN: { label: '待处理', type: 'danger' },
  ACKNOWLEDGED: { label: '已确认', type: 'warning' },
  RESOLVED: { label: '已解决', type: 'success' }
}

const SERVER_STATUS_META = {
  ONLINE: { label: '在线', type: 'success' },
  OFFLINE: { label: '离线', type: 'info' },
  MAINTENANCE: { label: '维护中', type: 'warning' }
}

const RULE_TYPE_META = {
  ERROR_COUNT: { label: '错误计数', type: 'danger' },
  KEYWORD: { label: '关键字匹配', type: 'warning' },
  LOG_RATE: { label: '日志量突增', type: 'primary' }
}

export function levelMeta(level) {
  return LEVEL_META[level] || { label: level || '-', type: 'info' }
}

export function severityMeta(severity) {
  return SEVERITY_META[severity] || { label: severity || '-', type: 'info' }
}

export function statusMeta(status) {
  return STATUS_META[status] || { label: status || '-', type: 'info' }
}

export function serverStatusMeta(status) {
  return SERVER_STATUS_META[status] || { label: status || '-', type: 'info' }
}

export function ruleTypeMeta(type) {
  return RULE_TYPE_META[type] || { label: type || '-', type: 'info' }
}

export function ruleCondition(rule) {
  if (!rule) return '-'
  if (rule.ruleType === 'ERROR_COUNT') {
    return `${rule.levelFilter || 'ERROR/FATAL'} 级别日志 ≥ ${rule.threshold} 条`
  }
  if (rule.ruleType === 'KEYWORD') {
    return `包含「${rule.keyword || ''}」≥ ${rule.threshold} 条`
  }
  return `日志总量 ≥ ${rule.threshold} 条`
}

export function formatWindow(seconds) {
  const value = Number(seconds) || 0
  if (value < 60) return `${value} 秒`
  if (value % 60 === 0) return `${value / 60} 分钟`
  return `${Math.floor(value / 60)} 分 ${value % 60} 秒`
}

export function formatNumber(value) {
  const number = Number(value) || 0
  return number.toLocaleString('zh-CN')
}

export function shortTime(value) {
  if (!value) return '-'
  return value.length > 16 ? value.slice(5, 16) : value
}

/** 把异常类型翻译成一句大白话，方便演示时解释。 */
export function friendlyAnomalyText(anomaly) {
  if (!anomaly) return ''
  if (anomaly.type === 'ERROR_COUNT') {
    return '错误日志在短时间内明显变多，服务器可能出了问题。'
  }
  if (anomaly.type === 'KEYWORD') {
    return '日志里出现了需要警惕的关键字。'
  }
  if (anomaly.type === 'LOG_RATE') {
    return '日志数量突然变多，可能是流量激增或异常刷屏。'
  }
  return ''
}

/** 规则类型的通俗说明。 */
export function ruleTypeHint(type) {
  if (type === 'ERROR_COUNT') {
    return '最近的日志里，指定级别的条数超过阈值就报警。'
  }
  if (type === 'KEYWORD') {
    return '日志里出现某个关键字超过阈值就报警，比如 OutOfMemoryError。'
  }
  return '一段时间内日志数量突然变多就报警。'
}

/** 针对 OOM / 超时日志的一句通俗解释。 */
export function logMessageTip(message) {
  if (!message) return ''
  if (message.includes('OutOfMemoryError')) {
    return 'OOM：程序内存不够用了，服务器可能卡死或退出。'
  }
  if (/timeout/i.test(message)) {
    return '超时：等待响应时间太久，匹配服或数据库可能变慢。'
  }
  return ''
}
