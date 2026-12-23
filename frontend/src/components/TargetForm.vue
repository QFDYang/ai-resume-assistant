<template>
  <el-dialog v-model="visible" :title="isEdit ? '编辑目标职位' : '添加目标职位'" width="600px">
    <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
      <el-form-item label="职位名称" prop="title">
        <el-input v-model="form.title" placeholder="请输入职位名称" maxlength="128" />
      </el-form-item>
      <el-form-item label="公司名称" prop="company">
        <el-input v-model="form.company" placeholder="请输入公司名称（可选）" maxlength="128" />
      </el-form-item>
      <el-form-item label="职位JD" prop="jdText">
        <el-input v-model="form.jdText" type="textarea" :rows="8" placeholder="请输入职位描述（JD）" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="handleSubmit">确定</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, reactive, watch } from 'vue'
import type { FormInstance, FormRules } from 'element-plus'
import { ElMessage } from 'element-plus'
import { addTarget, updateTarget, getTarget } from '@/api/target'
import type { TargetDto } from '@/types'

const props = defineProps<{
  modelValue: boolean
  resumeId: number
  editId?: number | null
}>()
const emit = defineEmits<{
  'update:modelValue': [value: boolean]
  success: []
}>()

const visible = ref(props.modelValue)
const submitting = ref(false)
const formRef = ref<FormInstance>()
const isEdit = ref(false)

const form = reactive<TargetDto>({
  title: '',
  company: '',
  jdText: ''
})

const rules: FormRules = {
  title: [{ required: true, message: '职位名称不能为空', trigger: 'blur' }],
  jdText: [{ required: true, message: '职位JD不能为空', trigger: 'blur' }]
}

watch(() => props.modelValue, async (val) => {
  visible.value = val
  if (val) {
    if (props.editId) {
      isEdit.value = true
      try {
        const target = await getTarget(props.resumeId, props.editId)
        form.title = target.title
        form.company = target.company
        form.jdText = target.jdText
      } catch {
        ElMessage.error('获取目标职位详情失败')
      }
    } else {
      isEdit.value = false
      form.title = ''
      form.company = ''
      form.jdText = ''
    }
  }
})

watch(visible, (val) => emit('update:modelValue', val))

async function handleSubmit() {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    submitting.value = true
    try {
      if (isEdit.value && props.editId) {
        await updateTarget(props.resumeId, props.editId, { ...form })
        ElMessage.success('更新成功')
      } else {
        await addTarget(props.resumeId, { ...form })
        ElMessage.success('添加成功')
      }
      visible.value = false
      emit('success')
    } catch (e: any) {
      if (e?.msg) ElMessage.error(e.msg)
    } finally {
      submitting.value = false
    }
  })
}
</script>