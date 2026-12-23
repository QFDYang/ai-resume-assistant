<template>
  <div class="usage-page">
    <PageHeader title="用量统计" />

    <div class="controls">
      <el-radio-group v-model="days" @change="fetchStats">
        <el-radio-button :value="7">7天</el-radio-button>
        <el-radio-button :value="30">30天</el-radio-button>
        <el-radio-button :value="90">90天</el-radio-button>
      </el-radio-group>

      <el-radio-group v-model="viewType" class="view-switch">
        <el-radio-button value="calls">调用量</el-radio-button>
        <el-radio-button value="tokens">Token数</el-radio-button>
        <el-radio-button value="cost">成本</el-radio-button>
      </el-radio-group>

      <el-button @click="exportCsv" :disabled="pageData.records.length === 0">
        <el-icon><Download /></el-icon>
        导出CSV
      </el-button>
    </div>

    <el-card class="chart-card">
      <div v-if="statsLoading" class="chart-loading">
        <el-skeleton :rows="5" animated />
      </div>
      <UsageChart v-else :data="statsData" :view-type="viewType" />
    </el-card>

    <el-card class="table-card">
      <template #header>用量明细</template>
      <el-table :data="pageData.records" stripe v-loading="listLoading">
        <el-table-column label="时间" width="160">
          <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column prop="model" label="模型" width="160" />
        <el-table-column label="任务类型" width="120">
          <template #default="{ row }">{{ formatTaskType(row.taskType) }}</template>
        </el-table-column>
        <el-table-column prop="inputTokens" label="输入Token" width="120" />
        <el-table-column prop="outputTokens" label="输出Token" width="120" />
        <el-table-column label="耗时" width="100">
          <template #default="{ row }">{{ formatDuration(row.durationMs) }}</template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="currentPage"
        :page-size="pageSize"
        :total="pageData.total"
        layout="total, prev, pager, next"
        @current-change="fetchList"
        class="pagination"
      />
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { Download } from '@element-plus/icons-vue'
import { getUsageStats, getUsageList } from '@/api/usage'
import { formatDateTime, formatDuration, formatTaskType } from '@/utils/format'
import UsageChart from '@/components/UsageChart.vue'
import PageHeader from '@/components/PageHeader.vue'
import type { UsageStatsDto, UsageLog, Page } from '@/types'

const days = ref(30)
const viewType = ref<'calls' | 'tokens' | 'cost'>('calls')
const statsData = ref<UsageStatsDto[]>([])
const pageData = ref<Page<UsageLog>>({ records: [], total: 0, current: 1, size: 20 })
const currentPage = ref(1)
const pageSize = ref(20)
const statsLoading = ref(false)
const listLoading = ref(false)

async function fetchStats() {
  statsLoading.value = true
  try {
    statsData.value = await getUsageStats(days.value)
  } finally {
    statsLoading.value = false
  }
}

async function fetchList() {
  listLoading.value = true
  try {
    pageData.value = await getUsageList(currentPage.value, pageSize.value)
  } finally {
    listLoading.value = false
  }
}

function exportCsv() {
  const headers = ['时间', '模型', '任务类型', '输入Token', '输出Token', '耗时(ms)']
  const rows = pageData.value.records.map((r: UsageLog) => [
    formatDateTime(r.createdAt),
    r.model,
    formatTaskType(r.taskType),
    r.inputTokens,
    r.outputTokens,
    r.durationMs
  ])
  const csv = [headers, ...rows].map(row => row.join(',')).join('\n')
  const blob = new Blob(['\ufeff' + csv], { type: 'text/csv;charset=utf-8;' })
  const link = document.createElement('a')
  link.href = URL.createObjectURL(blob)
  link.download = `usage_${days.value}days_${new Date().toISOString().slice(0, 10)}.csv`
  link.click()
  URL.revokeObjectURL(link.href)
}

onMounted(() => {
  fetchStats()
  fetchList()
})
</script>

<style scoped>
.controls {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: var(--spacing-lg);
  flex-wrap: wrap;
  gap: var(--spacing-md);
}
.chart-card {
  margin-bottom: var(--spacing-lg);
}
.chart-loading {
  height: 350px;
  display: flex;
  align-items: center;
}
.table-card {
  margin-bottom: var(--spacing-lg);
}
.pagination {
  margin-top: var(--spacing-md);
  display: flex;
  justify-content: flex-end;
}
</style>