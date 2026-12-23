<template>
  <div class="resume-detail-page">
    <div v-if="resumeStore.currentResume" class="detail-content">
      <PageHeader>
        <template #title>
          <div class="header-left">
            <h2>{{ resumeStore.currentResume.filename }}</h2>
            <ParseStatus :status="resumeStore.currentResume.parseStatus" />
          </div>
        </template>
        <template #actions>
          <el-button size="small" @click="handleReparse">重新解析</el-button>
          <el-button v-if="!resumeStore.currentResume.isDefault" size="small" @click="handleSetDefault">设为默认</el-button>
          <el-button size="small" type="danger" plain @click="handleDelete">删除</el-button>
        </template>
      </PageHeader>

      <div v-if="resumeStore.currentResume.parseStatus === 'PENDING' || resumeStore.currentResume.parseStatus === 'PARSING'" class="loading-section">
        <el-skeleton :rows="5" animated />
        <p class="loading-text">正在解析中...</p>
      </div>

      <div v-else-if="resumeStore.currentResume.parseStatus === 'FAILED'" class="error-section">
        <el-alert :title="resumeStore.currentResume.parseError || '解析失败'" type="error" show-icon>
          <el-button type="primary" size="small" @click="handleReparse">重新解析</el-button>
        </el-alert>
      </div>

      <div v-else class="parsed-section">
        <ResumeInfoCard :parsed-json="resumeStore.currentResume.parsedJson" />

        <el-collapse>
          <el-collapse-item title="原始文本" name="raw">
            <pre class="raw-text">{{ resumeStore.currentResume.rawText }}</pre>
          </el-collapse-item>
        </el-collapse>

        <ReportList
          :resume-id="resumeStore.currentResume.id"
          @view="(id: number) => router.push(`/reports/${id}`)"
          @delete="handleDeleteReport"
        />

        <div class="target-entry">
          <el-button type="primary" @click="router.push(`/resumes/${resumeStore.currentResume.id}/targets`)">
            管理目标职位
          </el-button>
        </div>
      </div>
    </div>

    <EmptyState v-else description="简历不存在">
      <el-button @click="router.push('/resumes')">返回简历列表</el-button>
    </EmptyState>
  </div>
</template>

<script setup lang="ts">
import { onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useResumeStore } from '@/stores/resume'
import { deleteReport } from '@/api/report'
import ResumeInfoCard from '@/components/ResumeInfoCard.vue'
import ParseStatus from '@/components/ParseStatus.vue'
import ReportList from '@/components/ReportList.vue'
import EmptyState from '@/components/EmptyState.vue'
import PageHeader from '@/components/PageHeader.vue'

const route = useRoute()
const router = useRouter()
const resumeStore = useResumeStore()

async function handleReparse() {
  const id = Number(route.params.id)
  try {
    await resumeStore.reparse(id)
    ElMessage.success('已重新发起解析')
    resumeStore.startDetailPolling(id)
  } catch (e: any) {
    if (e?.msg) ElMessage.error(e.msg)
  }
}

async function handleSetDefault() {
  const id = Number(route.params.id)
  try {
    await resumeStore.setDefault(id)
    ElMessage.success('已设为默认简历')
  } catch (e: any) {
    if (e?.msg) ElMessage.error(e.msg)
  }
}

async function handleDelete() {
  const id = Number(route.params.id)
  try {
    await ElMessageBox.confirm('确定删除此简历？', '确认', { type: 'warning' })
    await resumeStore.deleteResume(id)
    ElMessage.success('删除成功')
    router.push('/resumes')
  } catch (e: any) {
    if (e !== 'cancel' && e?.msg) ElMessage.error(e.msg)
  }
}

async function handleDeleteReport(id: number) {
  try {
    await ElMessageBox.confirm('确定删除此评估报告？', '确认', { type: 'warning' })
    await deleteReport(id)
    ElMessage.success('删除成功')
  } catch (e: any) {
    if (e !== 'cancel' && e?.msg) ElMessage.error(e.msg)
  }
}

onMounted(async () => {
  const id = Number(route.params.id)
  try {
    await resumeStore.fetchDetail(id)
    if (resumeStore.currentResume?.parseStatus === 'PENDING' || resumeStore.currentResume?.parseStatus === 'PARSING') {
      resumeStore.startDetailPolling(id)
    }
  } catch {
    resumeStore.currentResume = null
  }
})

onUnmounted(() => {
  resumeStore.stopPolling()
})
</script>

<style scoped>
.header-left {
  display: flex;
  align-items: center;
  gap: var(--spacing-md);
}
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
.raw-text {
  white-space: pre-wrap;
  word-break: break-word;
  max-height: 400px;
  overflow-y: auto;
}
.target-entry {
  margin-top: var(--spacing-lg);
}
</style>