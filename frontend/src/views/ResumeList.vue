<template>
  <div class="resume-list-page">
    <PageHeader title="简历管理">
      <el-upload
        :show-file-list="false"
        :before-upload="handleBeforeUpload"
        :http-request="handleUpload"
        accept=".pdf,.docx"
        :drag="true"
        class="upload-trigger"
      >
        <el-button type="primary" :loading="uploading">上传简历</el-button>
      </el-upload>
    </PageHeader>

    <div v-if="loading" class="loading-grid">
      <el-skeleton v-for="i in 3" :key="i" :rows="3" animated class="skeleton-card" />
    </div>

    <EmptyState v-else-if="filteredResumes.length === 0" :description="searchQuery ? '未找到匹配的简历' : '暂无简历，请上传'" />

    <template v-else>
      <el-input v-model="searchQuery" placeholder="搜索简历..." prefix-icon="Search" clearable class="search-input" />
      <div class="resume-grid">
        <ResumeCard
          v-for="resume in filteredResumes"
          :key="resume.id"
          :resume="resume"
          @click="router.push(`/resumes/${resume.id}`)"
          @set-default="handleSetDefault(resume.id)"
          @delete="handleDelete(resume.id)"
        />
      </div>
    </template>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref, onUnmounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useResumeStore } from '@/stores/resume'
import ResumeCard from '@/components/ResumeCard.vue'
import EmptyState from '@/components/EmptyState.vue'
import PageHeader from '@/components/PageHeader.vue'

const router = useRouter()
const resumeStore = useResumeStore()
const uploading = ref(false)
const loading = ref(false)
const searchQuery = ref('')

const filteredResumes = computed(() => {
  if (!searchQuery.value) return resumeStore.resumeList
  const q = searchQuery.value.toLowerCase()
  return resumeStore.resumeList.filter(r => r.filename.toLowerCase().includes(q))
})

function handleBeforeUpload(file: File): boolean {
  const ext = file.name.toLowerCase().split('.').pop()
  if (!ext || !['pdf', 'docx'].includes(ext)) {
    ElMessage.error('仅支持 PDF/DOCX 格式')
    return false
  }
  if (file.size > 20 * 1024 * 1024) {
    ElMessage.error('文件大小不能超过 20MB')
    return false
  }
  return true
}

async function handleUpload(options: any) {
  if (uploading.value) return
  uploading.value = true
  try {
    await resumeStore.upload(options.file)
    ElMessage.success('上传成功，正在解析...')
  } catch (e: any) {
    if (e?.msg) ElMessage.error(e.msg)
  } finally {
    uploading.value = false
  }
}

async function handleSetDefault(id: number) {
  try {
    await resumeStore.setDefault(id)
    ElMessage.success('已设为默认简历')
  } catch (e: any) {
    if (e?.msg) ElMessage.error(e.msg)
  }
}

async function handleDelete(id: number) {
  try {
    await ElMessageBox.confirm('确定删除此简历？关联的目标职位和评估报告也会被删除', '确认', { type: 'warning' })
    await resumeStore.deleteResume(id)
    ElMessage.success('删除成功')
  } catch (e: any) {
    if (e !== 'cancel' && e?.msg) ElMessage.error(e.msg)
  }
}

onMounted(async () => {
  loading.value = true
  try {
    await resumeStore.fetchList()
  } finally {
    loading.value = false
  }
})

onUnmounted(() => {
  resumeStore.stopPolling()
})
</script>

<style scoped>
.search-input {
  margin-bottom: var(--spacing-md);
  max-width: 400px;
}
.loading-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
  gap: var(--spacing-md);
}
.skeleton-card {
  padding: var(--spacing-md);
  border-radius: var(--radius-md);
  background: var(--color-bg-card);
}
.resume-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
  gap: var(--spacing-md);
}
.upload-trigger {
  display: inline-block;
}
</style>