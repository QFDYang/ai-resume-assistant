<template>
  <div class="interview-page">
    <div class="interview-layout">
      <div class="chat-area">
        <div class="chat-messages" ref="messagesRef">
          <template v-for="group in interviewStore.messageGroups" :key="`${group.round}-${group.questionIdx}`">
            <div class="group-header">{{ formatRound(group.round) }} - 第{{ group.questionIdx + 1 }}题</div>
            <ChatBubble v-if="group.question" role="QUESTION" :content="group.question.content" />
            <ChatBubble v-if="group.answer" role="ANSWER" :content="group.answer.content" />
            <ChatBubble v-if="group.feedback" role="FEEDBACK" :content="group.feedback.content" />
          </template>

          <div v-if="interviewStore.isStreaming" class="streaming-bubble">
            <ChatBubble :role="interviewStore.status === 'ASKING' ? 'QUESTION' : 'FEEDBACK'" :content="interviewStore.streamingContent" />
            <span class="typing-cursor" />
          </div>
        </div>

        <div class="chat-input-area">
          <template v-if="interviewStore.effectiveStatus === 'ASKING' && !interviewStore.isStreaming">
            <el-button type="primary" @click="handleGetQuestion">获取问题</el-button>
          </template>

          <template v-if="interviewStore.effectiveStatus === 'ANSWERING' && !interviewStore.answerSubmitted && !interviewStore.isStreaming">
            <el-input v-model="answerInput" type="textarea" :rows="3" placeholder="请输入你的回答" />
            <el-button type="primary" @click="handleSubmitAnswer" :loading="submitting">提交答案</el-button>
          </template>

          <template v-if="interviewStore.effectiveStatus === 'ANSWERING' && interviewStore.answerSubmitted && !interviewStore.isStreaming">
            <el-button type="warning" @click="handleGetFeedback">获取反馈</el-button>
          </template>

          <template v-if="interviewStore.effectiveStatus === 'PAUSED'">
            <el-button type="success" @click="handleResume">恢复面试</el-button>
          </template>

          <template v-if="interviewStore.effectiveStatus === 'DONE'">
            <el-button type="primary" @click="handleViewReport" :loading="reportLoading">查看最终报告</el-button>
          </template>

          <template v-if="interviewStore.effectiveStatus === 'EXPIRED'">
            <el-alert title="面试已过期" type="error" show-icon :closable="false" />
          </template>
        </div>
      </div>

      <div class="info-area">
        <InterviewProgress :current-round="interviewStore.currentRound" :current-question-idx="interviewStore.currentQuestionIdx" />

        <div class="status-section">
          <div class="status-row">
            <span>状态：</span>
            <el-tag :type="statusTagType" size="small">{{ statusText }}</el-tag>
          </div>
          <div v-if="!interviewStore.isExpired && interviewStore.expireAt" class="countdown">
            剩余时间：{{ countdown }}
          </div>
        </div>

        <div class="action-section">
          <el-button v-if="['ASKING', 'ANSWERING'].includes(interviewStore.effectiveStatus)" size="small" @click="handlePause">
            暂停面试
          </el-button>
        </div>

        <el-dialog v-model="showReport" title="面试最终报告" width="80%" top="5vh">
          <InterviewReportCard v-if="interviewStore.interviewReport" :report="interviewStore.interviewReport" />
        </el-dialog>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted, watch, nextTick } from 'vue'
import { useRoute, onBeforeRouteLeave } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useInterviewStore } from '@/stores/interview'
import { formatRound } from '@/utils/format'
import ChatBubble from '@/components/ChatBubble.vue'
import InterviewProgress from '@/components/InterviewProgress.vue'
import InterviewReportCard from '@/components/InterviewReportCard.vue'

const route = useRoute()
const interviewStore = useInterviewStore()
const answerInput = ref('')
const submitting = ref(false)
const reportLoading = ref(false)
const showReport = ref(false)
const messagesRef = ref<HTMLDivElement>()
let countdownTimer: number | null = null
const countdown = ref('')

const statusTagType = computed(() => {
  switch (interviewStore.effectiveStatus) {
    case 'ASKING': return 'primary'
    case 'ANSWERING': return 'success'
    case 'PAUSED': return 'warning'
    case 'DONE': return 'success'
    case 'EXPIRED': return 'danger'
    default: return 'info'
  }
})

const statusText = computed(() => {
  switch (interviewStore.effectiveStatus) {
    case 'ASKING': return '等待获取问题'
    case 'ANSWERING': return '等待答题'
    case 'PAUSED': return '已暂停'
    case 'DONE': return '已完成'
    case 'EXPIRED': return '已过期'
    default: return interviewStore.effectiveStatus
  }
})

function updateCountdown() {
  if (!interviewStore.expireAt || interviewStore.isExpired) {
    countdown.value = '已过期'
    return
  }
  const remaining = new Date(interviewStore.expireAt).getTime() - Date.now()
  if (remaining <= 0) {
    countdown.value = '已过期'
    return
  }
  const minutes = Math.floor(remaining / 60000)
  const seconds = Math.floor((remaining % 60000) / 1000)
  countdown.value = `${minutes}分${seconds}秒`
}

function scrollToBottom() {
  nextTick(() => {
    if (messagesRef.value) {
      messagesRef.value.scrollTop = messagesRef.value.scrollHeight
    }
  })
}

async function handleGetQuestion() {
  if (!interviewStore.sessionId) return
  interviewStore.startStream(interviewStore.sessionId)
}

async function handleSubmitAnswer() {
  if (!interviewStore.sessionId || !answerInput.value.trim()) {
    ElMessage.warning('请输入回答')
    return
  }
  submitting.value = true
  try {
    await interviewStore.submitAnswer(interviewStore.sessionId, answerInput.value)
    answerInput.value = ''
    scrollToBottom()
  } catch (e: any) {
    if (e?.msg) ElMessage.error(e.msg)
  } finally {
    submitting.value = false
  }
}

async function handleGetFeedback() {
  if (!interviewStore.sessionId) return
  interviewStore.startFeedback(interviewStore.sessionId)
}

async function handlePause() {
  if (!interviewStore.sessionId) return
  try {
    await interviewStore.pause(interviewStore.sessionId)
    ElMessage.success('已暂停面试')
  } catch (e: any) {
    if (e?.msg) ElMessage.error(e.msg)
  }
}

async function handleResume() {
  if (!interviewStore.sessionId) return
  try {
    await interviewStore.resumeSession(interviewStore.sessionId)
    ElMessage.success('已恢复面试')
  } catch (e: any) {
    if (e?.msg) ElMessage.error(e.msg)
  }
}

async function handleViewReport() {
  if (!interviewStore.sessionId) return
  reportLoading.value = true
  try {
    await interviewStore.fetchReport(interviewStore.sessionId)
    showReport.value = true
  } catch (e: any) {
    if (e?.msg) ElMessage.error(e.msg)
  } finally {
    reportLoading.value = false
  }
}

onBeforeRouteLeave(async (_to, _from) => {
  if (['ASKING', 'ANSWERING', 'PAUSED'].includes(interviewStore.effectiveStatus)) {
    try {
      await ElMessageBox.confirm('离开将中断面试，确定吗？', '提示', { type: 'warning' })
      return true
    } catch {
      return false
    }
  }
  return true
})

watch(() => interviewStore.streamingContent, scrollToBottom)
watch(() => interviewStore.messages.length, scrollToBottom)

onMounted(async () => {
  const id = Number(route.params.id)
  try {
    await interviewStore.restore(id)
  } catch {
    ElMessage.error('面试会话不存在')
    return
  }
  countdownTimer = window.setInterval(updateCountdown, 1000)
  updateCountdown()
  scrollToBottom()
})

onUnmounted(() => {
  interviewStore.abortStream()
  if (countdownTimer) clearInterval(countdownTimer)
})
</script>

<style scoped>
.interview-page {
  height: calc(100vh - 120px);
}
.interview-layout {
  display: flex;
  gap: var(--spacing-md);
  height: 100%;
}
.chat-area {
  flex: 1;
  display: flex;
  flex-direction: column;
  background: var(--color-bg-card);
  border-radius: var(--radius-md);
  padding: var(--spacing-md);
}
.chat-messages {
  flex: 1;
  overflow-y: auto;
  padding: var(--spacing-sm);
}
.group-header {
  font-size: var(--font-size-xs);
  color: var(--color-text-secondary);
  margin: 12px 0 var(--spacing-sm);
  padding-left: var(--spacing-xs);
  border-left: 3px solid var(--color-border-light);
}
.streaming-bubble {
  opacity: 0.7;
  position: relative;
}
.typing-cursor {
  display: inline-block;
  width: 2px;
  height: 16px;
  background: var(--color-primary);
  animation: blink 1s infinite;
  vertical-align: middle;
  margin-left: var(--spacing-xs);
}
@keyframes blink {
  0%, 50% { opacity: 1; }
  51%, 100% { opacity: 0; }
}
.chat-input-area {
  padding-top: var(--spacing-md);
  border-top: 1px solid var(--color-border);
  display: flex;
  gap: var(--spacing-sm);
  align-items: flex-end;
}
.chat-input-area .el-input {
  flex: 1;
}
.info-area {
  width: 300px;
  background: var(--color-bg-card);
  border-radius: var(--radius-md);
  padding: var(--spacing-md);
}
.status-section {
  margin-top: var(--spacing-md);
}
.status-row {
  display: flex;
  align-items: center;
  gap: var(--spacing-sm);
  margin-bottom: var(--spacing-sm);
}
.countdown {
  color: var(--color-warning);
  font-size: var(--font-size-sm);
}
.action-section {
  margin-top: var(--spacing-md);
}

@media (max-width: 768px) {
  .interview-layout {
    flex-direction: column;
  }
  .info-area {
    width: 100%;
  }
}
</style>