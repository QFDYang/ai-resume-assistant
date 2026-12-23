<template>
  <div class="kb-page">
    <PageHeader title="知识库">
      <el-upload
        :show-file-list="false"
        :before-upload="handleBeforeUpload"
        :http-request="handleUpload"
        accept=".pdf,.docx,.txt,.md"
        :drag="true"
        class="upload-trigger"
      >
        <el-button type="primary" :loading="uploading">上传文档</el-button>
      </el-upload>
    </PageHeader>

    <div v-if="loading" class="loading-grid">
      <el-skeleton v-for="i in 3" :key="i" :rows="3" animated class="skeleton-card" />
    </div>

    <EmptyState v-else-if="filteredDocs.length === 0" :description="searchQuery ? '未找到匹配的文档' : '暂无知识库文档'" />

    <template v-else>
      <el-input v-model="searchQuery" placeholder="搜索文档..." prefix-icon="Search" clearable class="search-input" />
      <div class="doc-grid">
        <KbDocCard
          v-for="doc in filteredDocs"
          :key="doc.id"
          :doc="doc"
          @delete="handleDelete(doc.id)"
        />
      </div>
    </template>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listKbDocs, uploadKbDoc, deleteKbDoc } from '@/api/kb'
import { createPoller } from '@/utils/poll'
import KbDocCard from '@/components/KbDocCard.vue'
import EmptyState from '@/components/EmptyState.vue'
import PageHeader from '@/components/PageHeader.vue'
import type { KbDoc } from '@/types'

const docs = ref<KbDoc[]>([])
const uploading = ref(false)
const loading = ref(false)
const searchQuery = ref('')
let poller: { stop: () => void } | null = null

const filteredDocs = computed(() => {
  if (!searchQuery.value) return docs.value
  const q = searchQuery.value.toLowerCase()
  return docs.value.filter(d => d.filename.toLowerCase().includes(q))
})

async function fetchDocs() {
  docs.value = await listKbDocs()
}

function handleBeforeUpload(file: File): boolean {
  const ext = file.name.toLowerCase().split('.').pop()
  if (!ext || !['pdf', 'docx', 'txt', 'md'].includes(ext)) {
    ElMessage.error('仅支持 PDF/DOCX/TXT/MD 格式')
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
    await uploadKbDoc(options.file)
    ElMessage.success('上传成功，正在索引...')
    await fetchDocs()
    startPolling()
  } catch (e: any) {
    if (e?.msg) ElMessage.error(e.msg)
  } finally {
    uploading.value = false
  }
}

async function handleDelete(id: number) {
  try {
    await ElMessageBox.confirm('确定删除此文档？关联的向量数据也会被删除', '确认', { type: 'warning' })
    await deleteKbDoc(id)
    ElMessage.success('删除成功')
    fetchDocs()
  } catch (e: any) {
    if (e !== 'cancel' && e?.msg) ElMessage.error(e.msg)
  }
}

function startPolling() {
  stopPolling()
  poller = createPoller(async () => {
    await fetchDocs()
    const hasIndexing = docs.value.some(d => d.status === 'INDEXING')
    return hasIndexing
  }, 2000)
}

function stopPolling() {
  if (poller) {
    poller.stop()
    poller = null
  }
}

onMounted(async () => {
  loading.value = true
  try {
    await fetchDocs()
  } finally {
    loading.value = false
  }
})

onUnmounted(() => {
  stopPolling()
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
.doc-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
  gap: var(--spacing-md);
}
.upload-trigger {
  display: inline-block;
}
</style>