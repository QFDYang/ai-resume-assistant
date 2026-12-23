<template>
  <div class="report-list">
    <div class="header">
      <h3>评估报告</h3>
      <el-button type="primary" size="small" @click="showAssessDialog = true">发起评估</el-button>
    </div>

    <el-empty v-if="reports.length === 0" description="暂无评估报告" />

    <el-table v-else :data="reports" stripe>
      <el-table-column label="目标职位">
        <template #default="{ row }">
          {{ targetMap[row.targetId] || `职位#${row.targetId}` }}
        </template>
      </el-table-column>
      <el-table-column label="分数" prop="score" width="80">
        <template #default="{ row }">
          <span :class="scoreClass(row.score)">{{ row.score }}</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="statusTagType(row.status)" size="small">{{ statusText(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="基线" width="60">
        <template #default="{ row }">
          <el-tag v-if="row.isFallback" type="warning" size="small">基线</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="时间" width="160">
        <template #default="{ row }">
          {{ formatDateTime(row.createdAt) }}
        </template>
      </el-table-column>
      <el-table-column label="操作" width="120">
        <template #default="{ row }">
          <el-button size="small" @click="$emit('view', row.id)">查看</el-button>
          <el-button size="small" type="danger" plain @click="$emit('delete', row.id)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="showAssessDialog" title="发起评估" width="400px">
      <div v-if="targets.length === 0" class="no-targets">
        <el-empty description="请先添加目标职位">
          <el-button type="primary" @click="goToTargets">添加目标职位</el-button>
        </el-empty>
      </div>
      <div v-else>
        <p>请选择目标职位：</p>
        <el-select v-model="selectedTargetId" placeholder="选择目标职位" style="width: 100%">
          <el-option v-for="t in targets" :key="t.id" :label="t.title" :value="t.id" />
        </el-select>
      </div>
      <template #footer>
        <el-button @click="showAssessDialog = false">取消</el-button>
        <el-button v-if="targets.length > 0" type="primary" :loading="assessing" @click="handleAssess">开始评估</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { listReports, createReport, deleteReport } from '@/api/report'
import { listTargets } from '@/api/target'
import { formatDateTime } from '@/utils/format'
import type { AssessmentReportVo, JobTarget } from '@/types'

const props = defineProps<{ resumeId: number }>()
const emit = defineEmits<{
  view: [id: number]
  delete: [id: number]
}>()

const router = useRouter()
const reports = ref<AssessmentReportVo[]>([])
const targets = ref<JobTarget[]>([])
const targetMap = ref<Record<number, string>>({})
const showAssessDialog = ref(false)
const selectedTargetId = ref<number | null>(null)
const assessing = ref(false)

async function fetchReports() {
  reports.value = await listReports(props.resumeId)
}

async function fetchTargets() {
  targets.value = await listTargets(props.resumeId)
  targetMap.value = {}
  for (const t of targets.value) {
    targetMap.value[t.id] = t.title
  }
}

function scoreClass(score: number) {
  if (score >= 70) return 'score-high'
  if (score >= 40) return 'score-mid'
  return 'score-low'
}

function statusTagType(status: string) {
  switch (status) {
    case 'DONE': return 'success'
    case 'FAILED': return 'danger'
    case 'RUNNING': return 'warning'
    default: return 'info'
  }
}

function statusText(status: string) {
  switch (status) {
    case 'PENDING': return '等待中'
    case 'RUNNING': return '评估中'
    case 'DONE': return '已完成'
    case 'FAILED': return '失败'
    default: return status
  }
}

function goToTargets() {
  showAssessDialog.value = false
  router.push(`/resumes/${props.resumeId}/targets`)
}

async function handleAssess() {
  if (!selectedTargetId.value) {
    ElMessage.warning('请选择目标职位')
    return
  }
  assessing.value = true
  try {
    const result = await createReport({ resumeId: props.resumeId, targetId: selectedTargetId.value })
    showAssessDialog.value = false
    router.push(`/reports/${result.id}`)
  } catch (e: any) {
    if (e?.code === 422) {
      ElMessage.warning(e.msg || '评估正在进行中')
      await fetchReports()
      showAssessDialog.value = false
    }
  } finally {
    assessing.value = false
  }
}

async function handleDelete(id: number) {
  await deleteReport(id)
  await fetchReports()
}

onMounted(() => {
  fetchReports()
  fetchTargets()
})

watch(() => props.resumeId, () => {
  fetchReports()
  fetchTargets()
})

defineExpose({ fetchReports, handleDelete })
</script>

<style scoped>
.header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: var(--spacing-md);
}
.header h3 {
  margin: 0;
}
.score-high {
  color: var(--color-success);
  font-weight: bold;
}
.score-mid {
  color: var(--color-warning);
  font-weight: bold;
}
.score-low {
  color: var(--color-danger);
  font-weight: bold;
}
.no-targets {
  padding: var(--spacing-lg) 0;
}
</style>