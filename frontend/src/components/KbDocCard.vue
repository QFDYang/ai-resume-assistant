<template>
  <el-card class="kb-doc-card" shadow="hover">
    <div class="card-header">
      <span class="filename">{{ doc.filename }}</span>
      <span class="status">
        <el-icon v-if="doc.status === 'INDEXING'" class="is-loading"><Loading /></el-icon>
        <el-tag :type="tagType" size="small">{{ statusText }}</el-tag>
      </span>
    </div>
    <div class="card-body">
      <span v-if="doc.status === 'DONE'" class="chunk-count">{{ doc.chunkCount }} 个分片</span>
      <span class="upload-time">{{ formatDateTime(doc.createdAt) }}</span>
    </div>
    <div class="card-actions">
      <el-button size="small" type="danger" plain @click="$emit('delete')">删除</el-button>
    </div>
  </el-card>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { Loading } from '@element-plus/icons-vue'
import { formatDateTime } from '@/utils/format'
import type { KbDoc } from '@/types'

const props = defineProps<{ doc: KbDoc }>()
defineEmits<{ delete: [] }>()

const tagType = computed(() => {
  switch (props.doc.status) {
    case 'DONE': return 'success'
    case 'FAILED': return 'danger'
    case 'INDEXING': return 'warning'
    default: return 'info'
  }
})

const statusText = computed(() => {
  switch (props.doc.status) {
    case 'INDEXING': return '索引中...'
    case 'DONE': return '索引完成'
    case 'FAILED': return '索引失败'
    default: return props.doc.status
  }
})
</script>

<style scoped>
.kb-doc-card {
  margin-bottom: var(--spacing-md);
  transition: box-shadow var(--transition-fast);
}
.kb-doc-card:hover {
  box-shadow: var(--shadow-hover);
}
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.filename {
  font-weight: bold;
}
.status {
  display: flex;
  align-items: center;
  gap: var(--spacing-xs);
}
.card-body {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin: 12px 0;
}
.chunk-count {
  color: var(--color-success);
  font-size: var(--font-size-xs);
}
.upload-time {
  color: var(--color-text-secondary);
  font-size: var(--font-size-xs);
}
.card-actions {
  display: flex;
  justify-content: flex-end;
}
.is-loading {
  animation: rotating 1.5s linear infinite;
}
@keyframes rotating {
  from { transform: rotate(0); }
  to { transform: rotate(360deg); }
}
</style>