<template>
  <div class="chat-bubble" :class="roleClass">
    <div class="avatar">
      <el-icon v-if="role === 'QUESTION' || role === 'FEEDBACK'"><User /></el-icon>
      <el-icon v-else><Avatar /></el-icon>
    </div>
    <div class="bubble-content">
      <div v-if="role === 'FEEDBACK'" class="feedback-tag">反馈</div>
      <div class="text">{{ content }}</div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { User, Avatar } from '@element-plus/icons-vue'

const props = defineProps<{
  role: string
  content: string
}>()

const roleClass = computed(() => {
  switch (props.role) {
    case 'QUESTION': return 'question'
    case 'ANSWER': return 'answer'
    case 'FEEDBACK': return 'feedback'
    default: return ''
  }
})
</script>

<style scoped>
.chat-bubble {
  display: flex;
  gap: 12px;
  margin-bottom: var(--spacing-md);
}
.chat-bubble.answer {
  flex-direction: row-reverse;
}
.avatar {
  flex-shrink: 0;
  width: 36px;
  height: 36px;
  border-radius: var(--radius-circle);
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--color-bg-hover);
}
.bubble-content {
  max-width: 70%;
  padding: 12px var(--spacing-md);
  border-radius: var(--radius-lg);
  line-height: 1.6;
}
.question .bubble-content {
  background: var(--color-primary-light);
  color: var(--color-text-primary);
}
.answer .bubble-content {
  background: var(--color-success-light);
  color: var(--color-text-primary);
}
.feedback .bubble-content {
  background: var(--color-warning-light);
  color: var(--color-text-primary);
}
.feedback-tag {
  display: inline-block;
  font-size: var(--font-size-xs);
  color: var(--color-warning);
  margin-bottom: var(--spacing-xs);
}
.text {
  word-break: break-word;
  white-space: pre-wrap;
}
</style>