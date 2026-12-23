<template>
  <div class="settings-page">
    <PageHeader title="API配置" />

    <el-card class="config-card">
      <div class="config-status">
        <span>API Key状态：</span>
        <el-tag :type="configStore.hasKey ? 'success' : 'danger'">
          {{ configStore.hasKey ? '已配置' : '未配置' }}
        </el-tag>
      </div>
      <div class="config-info">
        <span>当前BaseUrl：</span>
        <span>{{ configStore.baseUrl || '默认' }}</span>
      </div>
    </el-card>

    <el-card class="update-card">
      <template #header>更新配置</template>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="120px">
        <el-form-item label="API Key" prop="apiKey">
          <el-input v-model="form.apiKey" type="password" placeholder="请输入API Key" show-password />
        </el-form-item>
        <el-form-item label="BaseUrl" prop="baseUrl">
          <el-input v-model="form.baseUrl" placeholder="请输入BaseUrl（可选，如 https://api.openai.com/v1）" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="updating" @click="handleUpdate">更新配置</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { useConfigStore } from '@/stores/config'
import PageHeader from '@/components/PageHeader.vue'

const configStore = useConfigStore()
const formRef = ref<FormInstance>()
const updating = ref(false)

const form = reactive({
  apiKey: '',
  baseUrl: ''
})

const rules: FormRules = {
  apiKey: [{ required: true, message: '请输入API Key', trigger: 'blur' }]
}

async function handleUpdate() {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    updating.value = true
    try {
      await configStore.update({ apiKey: form.apiKey, baseUrl: form.baseUrl || undefined })
      ElMessage.success('配置更新成功')
      form.apiKey = ''
      form.baseUrl = ''
    } catch (e: any) {
      if (e?.msg) ElMessage.error(e.msg)
    } finally {
      updating.value = false
    }
  })
}

onMounted(() => {
  configStore.fetch()
})
</script>

<style scoped>
.config-card {
  margin-bottom: var(--spacing-lg);
}
.config-status {
  display: flex;
  align-items: center;
  gap: var(--spacing-sm);
  margin-bottom: var(--spacing-md);
}
.config-info {
  display: flex;
  align-items: center;
  gap: var(--spacing-sm);
}
.update-card {
  max-width: 600px;
}
</style>