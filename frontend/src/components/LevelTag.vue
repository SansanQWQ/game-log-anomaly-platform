<template>
  <el-tag :type="meta.type" :effect="meta.effect || 'light'" size="small" class="level-tag">
    {{ meta.label }}
  </el-tag>
</template>

<script setup>
import { computed } from 'vue'
import { levelMeta } from '../utils/format'

const props = defineProps({
  level: { type: String, default: '' }
})

const meta = computed(() => levelMeta(props.level))
</script>

<style scoped>
.level-tag {
  min-width: 54px;
  justify-content: center;
  font-weight: 600;
  letter-spacing: 0.3px;
}
</style>
