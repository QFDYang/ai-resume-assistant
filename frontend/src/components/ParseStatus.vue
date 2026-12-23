<template>
  <span class="parse-status">
    <el-icon v-if="status === 'PENDING' || status === 'PARSING'" class="is-loading">
      <Loading />
    </el-icon>
    <el-tag :type="tagType" size="small">{{ statusText }}</el-tag>
  </span>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { Loading } from '@element-plus/icons-vue'

const props = defineProps<{ status: string }>()

const tagType = computed(() => {
  switch (props.status) {
    case 'DONE': return 'success'
    case 'FAILED': return 'danger'
    case 'PENDING': return 'info'
    case 'PARSING': return 'warning'
    default: return 'info'
  }
})

const statusText = computed(() => {
  switch (props.status) {
    case 'PENDING': return '等待解析'
    case 'PARSING': return '解析中...'
    case 'DONE': return '解析完成'
    case 'FAILED': return '解析失败'
    default: return props.status
  }
})
</script>

<style scoped>
.parse-status {
  display: inline-flex;
  align-items: center;
  gap: var(--spacing-xs);
}
.is-loading {
  animation: rotating 1.5s linear infinite;
}
@keyframes rotating {
  from { transform: rotate(0); }
  to { transform: rotate(360deg); }
}
</style>