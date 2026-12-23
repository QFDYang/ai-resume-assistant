<template>
  <el-card class="resume-card" shadow="hover" @click="$emit('click')">
    <div class="card-header">
      <span class="filename">{{ resume.filename }}</span>
      <el-tag v-if="resume.isDefault" type="success" size="small">默认</el-tag>
    </div>
    <div class="card-body">
      <ParseStatus :status="resume.parseStatus" />
      <span class="upload-time">{{ formatDateTime(resume.createdAt) }}</span>
    </div>
    <div class="card-actions" @click.stop>
      <el-button v-if="!resume.isDefault" size="small" @click="$emit('setDefault')">设为默认</el-button>
      <el-button size="small" type="danger" plain @click="$emit('delete')">删除</el-button>
    </div>
  </el-card>
</template>

<script setup lang="ts">
import type { ResumeVo } from '@/types'
import { formatDateTime } from '@/utils/format'
import ParseStatus from './ParseStatus.vue'

defineProps<{ resume: ResumeVo }>()
defineEmits<{
  click: []
  setDefault: []
  delete: []
}>()
</script>

<style scoped>
.resume-card {
  cursor: pointer;
  margin-bottom: var(--spacing-md);
  transition: box-shadow var(--transition-fast);
}
.resume-card:hover {
  box-shadow: var(--shadow-hover);
}
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.filename {
  font-weight: bold;
  font-size: var(--font-size-md);
}
.card-body {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin: 12px 0;
}
.upload-time {
  color: var(--color-text-secondary);
  font-size: var(--font-size-xs);
}
.card-actions {
  display: flex;
  gap: var(--spacing-sm);
}
</style>