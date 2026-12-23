<template>
  <div class="interview-report-card" v-if="report">
    <ReportScoreGauge :score="report.totalScore" />

    <div class="advice-section">
      <h3>综合建议</h3>
      <p class="advice-text">{{ report.advice }}</p>
    </div>

    <el-collapse v-model="activeNames">
      <el-collapse-item title="详细问答记录" name="detail">
        <div v-for="group in groups" :key="`${group.round}-${group.questionIdx}`" class="qa-group">
          <div class="qa-header">
            {{ formatRound(group.round) }} - 第{{ group.questionIdx + 1 }}题
          </div>
          <div v-if="group.question" class="qa-item question">
            <span class="qa-label">问题：</span>{{ group.question.content }}
          </div>
          <div v-if="group.answer" class="qa-item answer">
            <span class="qa-label">回答：</span>{{ group.answer.content }}
          </div>
          <div v-if="group.feedback" class="qa-item feedback">
            <span class="qa-label">反馈：</span>{{ group.feedback.content }}
          </div>
        </div>
      </el-collapse-item>
    </el-collapse>
  </div>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import ReportScoreGauge from './ReportScoreGauge.vue'
import { formatRound } from '@/utils/format'
import type { InterviewReport, InterviewMessage, MessageGroup } from '@/types'

const props = defineProps<{ report: InterviewReport }>()
const activeNames = ref<string[]>([])

const allMessages = computed<InterviewMessage[]>(() => {
  if (!props.report.roundsJson) return []
  try {
    return JSON.parse(props.report.roundsJson) as InterviewMessage[]
  } catch {
    return []
  }
})

const groups = computed<MessageGroup[]>(() => {
  const groupMap = new Map<string, MessageGroup>()
  for (const msg of allMessages.value) {
    const key = `${msg.round}-${msg.questionIdx}`
    if (!groupMap.has(key)) {
      groupMap.set(key, { round: msg.round, questionIdx: msg.questionIdx })
    }
    const group = groupMap.get(key)!
    if (msg.role === 'QUESTION') group.question = msg
    else if (msg.role === 'ANSWER') group.answer = msg
    else if (msg.role === 'FEEDBACK') group.feedback = msg
  }
  return Array.from(groupMap.values()).sort(
    (a, b) => a.round - b.round || a.questionIdx - b.questionIdx
  )
})
</script>

<style scoped>
.interview-report-card {
  padding: var(--spacing-md);
}
.advice-section {
  margin: var(--spacing-lg) 0;
}
.advice-section h3 {
  margin-bottom: var(--spacing-sm);
}
.advice-text {
  color: var(--color-text-regular);
  line-height: 1.8;
}
.qa-group {
  margin-bottom: var(--spacing-md);
  padding: 12px;
  border-radius: var(--radius-md);
  background: var(--color-bg-hover);
}
.qa-header {
  font-weight: bold;
  margin-bottom: var(--spacing-sm);
  color: var(--color-text-primary);
}
.qa-item {
  margin-bottom: 6px;
  line-height: 1.6;
}
.qa-label {
  font-weight: bold;
}
.qa-item.question {
  color: var(--color-primary);
}
.qa-item.answer {
  color: var(--color-success);
}
.qa-item.feedback {
  color: var(--color-warning);
}
</style>