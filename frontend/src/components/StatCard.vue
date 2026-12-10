<template>
  <div class="stat-card" :class="tone">
    <div class="stat-icon">
      <el-icon :size="22"><component :is="icon" /></el-icon>
    </div>
    <div class="stat-body">
      <div class="stat-title">{{ title }}</div>
      <div class="stat-value">
        {{ displayValue }}<span v-if="suffix" class="stat-suffix">{{ suffix }}</span>
      </div>
      <div class="stat-hint">{{ hint }}</div>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { formatNumber } from '../utils/format'

const props = defineProps({
  title: { type: String, required: true },
  value: { type: [Number, String], default: 0 },
  icon: { type: String, default: 'DataLine' },
  tone: { type: String, default: 'blue' },
  hint: { type: String, default: '' },
  suffix: { type: String, default: '' }
})

const displayValue = computed(() =>
  typeof props.value === 'number' ? formatNumber(props.value) : props.value
)
</script>

<style scoped>
.stat-card {
  position: relative;
  display: flex;
  gap: 16px;
  align-items: center;
  padding: 20px;
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 16px;
  box-shadow: var(--shadow);
  overflow: hidden;
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}

.stat-card::after {
  content: '';
  position: absolute;
  right: -30px;
  top: -30px;
  width: 100px;
  height: 100px;
  border-radius: 50%;
  opacity: 0.08;
  background: currentColor;
}

.stat-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 16px 36px rgba(23, 43, 99, 0.1);
}

.stat-icon {
  display: grid;
  place-items: center;
  width: 48px;
  height: 48px;
  border-radius: 13px;
  flex-shrink: 0;
}

.stat-title {
  font-size: 13px;
  color: var(--muted);
  margin-bottom: 5px;
}

.stat-value {
  font-size: 26px;
  font-weight: 700;
  line-height: 1.1;
  letter-spacing: -0.5px;
  color: var(--ink);
}

.stat-suffix {
  font-size: 13px;
  font-weight: 500;
  margin-left: 4px;
  color: var(--muted);
}

.stat-hint {
  margin-top: 4px;
  font-size: 12px;
  color: #98a2b3;
}

.blue { color: #4f7cff; }
.blue .stat-icon { background: #eef3ff; color: #4f7cff; }

.green { color: #12b76a; }
.green .stat-icon { background: #e8fbf2; color: #12b76a; }

.red { color: #f04438; }
.red .stat-icon { background: #fef0ef; color: #f04438; }

.purple { color: #8b5cf6; }
.purple .stat-icon { background: #f4efff; color: #8b5cf6; }

.orange { color: #f79009; }
.orange .stat-icon { background: #fff6e8; color: #f79009; }
</style>
