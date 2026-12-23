<template>
  <div class="target-list-page">
    <PageHeader title="目标职位">
      <el-button type="primary" @click="openAdd">添加目标职位</el-button>
    </PageHeader>

    <div v-if="loading" class="loading-section">
      <el-skeleton :rows="3" animated />
    </div>

    <EmptyState v-else-if="filteredTargets.length === 0" :description="searchQuery ? '未找到匹配的职位' : '暂无目标职位，请添加'" />

    <template v-else>
      <el-input v-model="searchQuery" placeholder="搜索职位..." prefix-icon="Search" clearable class="search-input" />
      <el-table :data="filteredTargets" stripe>
        <el-table-column prop="title" label="职位名称" />
        <el-table-column prop="company" label="公司" />
        <el-table-column label="JD" show-overflow-tooltip>
          <template #default="{ row }">{{ row.jdText?.substring(0, 100) }}...</template>
        </el-table-column>
        <el-table-column label="创建时间" width="160">
          <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="370">
          <template #default="{ row }">
            <el-button size="small" @click="openEdit(row.id)">编辑</el-button>
            <el-button size="small" type="primary" @click="handleAssess(row.id)">评估</el-button>
            <el-button size="small" type="success" @click="handleInterview(row.id)">面试</el-button>
            <el-button v-if="!trackedTargetIds.has(row.id)" size="small" type="success" plain @click="handleTrack(row.id)">加入追踪</el-button>
            <el-tag v-else size="small" type="success" effect="plain">已追踪</el-tag>
            <el-button size="small" type="danger" plain @click="handleDelete(row.id)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </template>

    <TargetForm v-model="showForm" :resume-id="resumeId" :edit-id="editId" @success="fetchTargets" />
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listTargets, deleteTarget } from '@/api/target'
import { addApplication, listApplications } from '@/api/application'
import { createReport } from '@/api/report'
import { startInterview } from '@/api/interview'
import { formatDateTime } from '@/utils/format'
import TargetForm from '@/components/TargetForm.vue'
import EmptyState from '@/components/EmptyState.vue'
import PageHeader from '@/components/PageHeader.vue'
import type { JobTarget } from '@/types'

const route = useRoute()
const router = useRouter()
const resumeId = Number(route.params.rid)
const targets = ref<JobTarget[]>([])
const showForm = ref(false)
const editId = ref<number | null>(null)
const loading = ref(false)
const searchQuery = ref('')
const trackedTargetIds = ref(new Set<number>())

const filteredTargets = computed(() => {
  if (!searchQuery.value) return targets.value
  const q = searchQuery.value.toLowerCase()
  return targets.value.filter(t =>
    t.title.toLowerCase().includes(q) || (t.company?.toLowerCase().includes(q) ?? false)
  )
})

async function fetchTargets() {
  loading.value = true
  try {
    const [targetRows, applicationRows] = await Promise.all([listTargets(resumeId), listApplications()])
    targets.value = targetRows
    trackedTargetIds.value = new Set(applicationRows.map(application => application.targetId))
  } finally {
    loading.value = false
  }
}

async function handleTrack(targetId: number) {
  try {
    await addApplication(targetId)
    ElMessage.success('已加入求职追踪')
    await fetchTargets()
  } catch (e: any) {
    if (e?.msg) ElMessage.error(e.msg)
  }
}

function openAdd() {
  editId.value = null
  showForm.value = true
}

function openEdit(id: number) {
  editId.value = id
  showForm.value = true
}

async function handleAssess(targetId: number) {
  try {
    const result = await createReport({ resumeId, targetId })
    router.push(`/reports/${result.id}`)
  } catch (e: any) {
    if (e?.code === 422) {
      ElMessage.warning(e.msg || '评估正在进行中，请稍后查看')
      router.push(`/resumes/${resumeId}`)
    } else if (e?.msg) {
      ElMessage.error(e.msg)
    }
  }
}

async function handleInterview(targetId: number) {
  try {
    const result = await startInterview({ targetId })
    router.push(`/interviews/${result.id}`)
  } catch (e: any) {
    if (e?.msg) ElMessage.error(e.msg)
  }
}

async function handleDelete(id: number) {
  try {
    await ElMessageBox.confirm('确定删除此目标职位？', '确认', { type: 'warning' })
    await deleteTarget(resumeId, id)
    ElMessage.success('删除成功')
    fetchTargets()
  } catch (e: any) {
    if (e !== 'cancel' && e?.msg) ElMessage.error(e.msg)
  }
}

onMounted(() => {
  fetchTargets()
})
</script>

<style scoped>
.search-input {
  margin-bottom: var(--spacing-md);
  max-width: 400px;
}
.loading-section {
  padding: var(--spacing-md);
}
</style>