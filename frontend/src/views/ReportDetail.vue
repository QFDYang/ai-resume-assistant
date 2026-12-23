<template>
  <div class="report-detail-page">
    <div v-if="report" class="detail-content">
      <PageHeader title="评估报告">
        <template #actions>
          <el-button v-if="report.status === 'DONE'" size="small" type="primary" plain :loading="creatingTasks" @click="handleCreateTasks">生成准备任务</el-button>
          <el-button size="small" type="danger" plain @click="handleDelete">删除报告</el-button>
        </template>
      </PageHeader>

      <div v-if="report.status === 'PENDING' || report.status === 'RUNNING'" class="loading-section">
        <el-skeleton :rows="5" animated />
        <p class="loading-text">AI正在评估中...</p>
      </div>

      <div v-else-if="report.status === 'FAILED'" class="error-section">
        <el-alert title="评估失败" type="error" show-icon>
          请返回重新发起评估
        </el-alert>
      </div>

      <div v-else class="report-content">
        <el-alert v-if="report.isFallback" type="warning" show-icon :closable="false" class="fallback-alert">
          此报告为关键词匹配基线结果，建议重新评估以获取更准确的分析
        </el-alert>

        <ReportScoreGauge :score="report.score" />

        <el-card class="matrix-card">
          <template #header>技能匹配矩阵</template>
          <SkillMatrix :match-json="report.matchJson" />
        </el-card>
      </div>
    </div>

    <EmptyState v-else description="报告不存在">
      <el-button @click="router.back()">返回</el-button>
    </EmptyState>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getReport, deleteReport } from '@/api/report'
import { createPrepTasksFromReport } from '@/api/prepTask'
import { createPoller } from '@/utils/poll'
import ReportScoreGauge from '@/components/ReportScoreGauge.vue'
import SkillMatrix from '@/components/SkillMatrix.vue'
import EmptyState from '@/components/EmptyState.vue'
import PageHeader from '@/components/PageHeader.vue'
import type { AssessmentReportVo } from '@/types'

const route = useRoute()
const router = useRouter()
const report = ref<AssessmentReportVo | null>(null)
const creatingTasks = ref(false)
let poller: { stop: () => void } | null = null

async function handleCreateTasks() {
  creatingTasks.value = true
  try {
    const tasks = await createPrepTasksFromReport(Number(route.params.id))
    if (!tasks.length) {
      ElMessage.info('这份报告没有明确差距项，可以在工作台手动添加准备任务。')
      return
    }
    ElMessage.success(`已整理 ${tasks.length} 项准备任务`)
    await router.push('/dashboard')
  } catch (e: any) {
    ElMessage.error(e?.msg || '生成准备任务失败')
  } finally {
    creatingTasks.value = false
  }
}

async function fetchReport() {
  const id = Number(route.params.id)
  try {
    report.value = await getReport(id)
    if (report.value && (report.value.status === 'PENDING' || report.value.status === 'RUNNING')) {
      startPolling(id)
    }
  } catch {
    report.value = null
  }
}

function startPolling(id: number) {
  stopPolling()
  poller = createPoller(async () => {
    try {
      report.value = await getReport(id)
      if (report.value.status === 'DONE' || report.value.status === 'FAILED') {
        return false
      }
      return true
    } catch {
      return false
    }
  }, 2000)
}

function stopPolling() {
  if (poller) {
    poller.stop()
    poller = null
  }
}

async function handleDelete() {
  try {
    await ElMessageBox.confirm('确定删除此评估报告？', '确认', { type: 'warning' })
    await deleteReport(Number(route.params.id))
    ElMessage.success('删除成功')
    router.back()
  } catch (e: any) {
    if (e !== 'cancel' && e?.msg) ElMessage.error(e.msg)
  }
}

onMounted(() => {
  fetchReport()
})

onUnmounted(() => {
  stopPolling()
})
</script>

<style scoped>
.loading-section {
  text-align: center;
  padding: var(--spacing-2xl);
}
.loading-text {
  color: var(--color-text-secondary);
  margin-top: var(--spacing-md);
}
.error-section {
  margin-bottom: var(--spacing-lg);
}
.fallback-alert {
  margin-bottom: var(--spacing-lg);
}
.matrix-card {
  margin-top: var(--spacing-lg);
}
</style>