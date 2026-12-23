<template>
  <div v-if="report">
    <el-table :data="report.matrix || []" stripe>
      <el-table-column prop="skill" label="技能" />
      <el-table-column label="是否匹配" width="100">
        <template #default="{ row }">
          <el-icon v-if="row.matched" color="var(--color-success)"><Check /></el-icon>
          <el-icon v-else color="var(--color-danger)"><Close /></el-icon>
        </template>
      </el-table-column>
      <el-table-column prop="resumeLevel" label="简历水平">
        <template #default="{ row }">
          <el-tag size="small">{{ row.resumeLevel || '-' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="jdLevel" label="JD要求">
        <template #default="{ row }">
          <el-tag size="small" type="warning">{{ row.jdLevel || '-' }}</el-tag>
        </template>
      </el-table-column>
    </el-table>

    <div v-if="report.highlights?.length" class="section">
      <h4>亮点</h4>
      <div class="tags">
        <el-tag v-for="(item, idx) in report.highlights" :key="idx" type="success" class="tag-item">
          {{ item }}
        </el-tag>
      </div>
    </div>

    <div v-if="report.gaps?.length" class="section">
      <h4>差距</h4>
      <div class="tags">
        <el-tag v-for="(item, idx) in report.gaps" :key="idx" type="danger" class="tag-item">
          {{ item }}
        </el-tag>
      </div>
    </div>
  </div>
  <el-empty v-else description="评估数据为空或格式异常" />
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { Check, Close } from '@element-plus/icons-vue'
import type { ReportSchema } from '@/types'

const props = defineProps<{ matchJson: string | null | undefined }>()

const report = computed<ReportSchema | null>(() => {
  if (!props.matchJson) return null
  try {
    return JSON.parse(props.matchJson) as ReportSchema
  } catch {
    return null
  }
})
</script>

<style scoped>
.section {
  margin-top: var(--spacing-lg);
}
.section h4 {
  margin-bottom: var(--spacing-sm);
}
.tags {
  display: flex;
  flex-wrap: wrap;
  gap: var(--spacing-sm);
}
.tag-item {
  margin: 0;
}
</style>