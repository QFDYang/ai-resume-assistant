import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import {
  startInterview as startApi,
  getSession as getSessionApi,
  getMessages as getMessagesApi,
  submitAnswer as submitAnswerApi,
  getInterviewReport as getReportApi,
  pauseInterview as pauseApi,
  resumeInterview as resumeApi
} from '@/api/interview'
import { connectSse } from '@/utils/sse'
import { useUserStore } from './user'
import type { InterviewMessage, MessageGroup, InterviewReport } from '@/types'

export const useInterviewStore = defineStore('interview', () => {
  const sessionId = ref<number | null>(null)
  const status = ref<string>('')
  const currentRound = ref<number>(0)
  const currentQuestionIdx = ref<number>(0)
  const expireAt = ref<string>('')
  const messages = ref<InterviewMessage[]>([])
  const messageGroups = ref<MessageGroup[]>([])
  const streamingContent = ref<string>('')
  const isStreaming = ref<boolean>(false)
  const answerSubmitted = ref<boolean>(false)
  const interviewReport = ref<InterviewReport | null>(null)
  let streamCtrl: AbortController | null = null

  const isExpired = computed(() => {
    if (!expireAt.value) return false
    return new Date(expireAt.value).getTime() < Date.now()
  })

  const effectiveStatus = computed(() => {
    if (isExpired.value) return 'EXPIRED'
    return status.value
  })

  function buildMessageGroups() {
    const groupMap = new Map<string, MessageGroup>()
    for (const msg of messages.value) {
      const key = `${msg.round}-${msg.questionIdx}`
      if (!groupMap.has(key)) {
        groupMap.set(key, { round: msg.round, questionIdx: msg.questionIdx })
      }
      const group = groupMap.get(key)!
      if (msg.role === 'QUESTION') group.question = msg
      else if (msg.role === 'ANSWER') group.answer = msg
      else if (msg.role === 'FEEDBACK') group.feedback = msg
    }
    messageGroups.value = Array.from(groupMap.values()).sort(
      (a, b) => a.round - b.round || a.questionIdx - b.questionIdx
    )
  }

  function checkAnswerSubmitted() {
    const key = `${currentRound.value}-${currentQuestionIdx.value}`
    const group = messageGroups.value.find(g => `${g.round}-${g.questionIdx}` === key)
    answerSubmitted.value = !!group?.answer
  }

  async function start(targetId: number) {
    const result = await startApi({ targetId })
    sessionId.value = result.id
    status.value = result.status
    currentRound.value = 1
    currentQuestionIdx.value = 0
    messages.value = []
    messageGroups.value = []
    streamingContent.value = ''
    isStreaming.value = false
    answerSubmitted.value = false
    interviewReport.value = null
    return result
  }

  async function restore(id: number) {
    sessionId.value = id
    try {
      const session = await getSessionApi(id)
      status.value = session.status
      currentRound.value = session.currentRound
      currentQuestionIdx.value = session.currentQuestionIdx
      expireAt.value = session.expireAt
    } catch {
      sessionId.value = null
      throw new Error('会话不存在')
    }
    try {
      const msgs = await getMessagesApi(id)
      messages.value = msgs
      buildMessageGroups()
      checkAnswerSubmitted()
    } catch {
      messages.value = []
      messageGroups.value = []
    }
  }

  async function fetchSession(id: number) {
    const session = await getSessionApi(id)
    status.value = session.status
    currentRound.value = session.currentRound
    currentQuestionIdx.value = session.currentQuestionIdx
    expireAt.value = session.expireAt
  }

  async function submitAnswer(id: number, answer: string) {
    const result = await submitAnswerApi(id, { answer })
    answerSubmitted.value = true
    const msg: InterviewMessage = {
      id: Date.now(),
      sessionId: id,
      userId: 0,
      role: 'ANSWER',
      content: answer,
      round: currentRound.value,
      questionIdx: currentQuestionIdx.value,
      createdAt: new Date().toISOString()
    }
    messages.value.push(msg)
    buildMessageGroups()
    return result
  }

  async function pause(id: number) {
    abortStream()
    const result = await pauseApi(id)
    status.value = 'PAUSED'
    return result
  }

  async function resumeSession(id: number) {
    const result = await resumeApi(id)
    await fetchSession(id)
    return result
  }

  async function fetchReport(id: number) {
    let retryCount = 0
    const maxRetry = 3
    while (retryCount < maxRetry) {
      try {
        const report = await getReportApi(id)
        interviewReport.value = report
        return report
      } catch (e: any) {
        if (e?.code === 404 && retryCount < maxRetry - 1) {
          retryCount++
          await new Promise(resolve => setTimeout(resolve, 3000))
          continue
        }
        throw e
      }
    }
    throw new Error('报告获取失败')
  }

  function startStream(id: number) {
    const userStore = useUserStore()
    if (!userStore.token) return
    streamingContent.value = ''
    isStreaming.value = true
    streamCtrl = connectSse({
      url: `/api/interviews/${id}/stream`,
      token: userStore.token,
      onMessage(data) {
        streamingContent.value += data
      },
      onDone() {
        const msg: InterviewMessage = {
          id: Date.now(),
          sessionId: id,
          userId: 0,
          role: 'QUESTION',
          content: streamingContent.value,
          round: currentRound.value,
          questionIdx: currentQuestionIdx.value,
          createdAt: new Date().toISOString()
        }
        messages.value.push(msg)
        buildMessageGroups()
        streamingContent.value = ''
        isStreaming.value = false
        status.value = 'ANSWERING'
        streamCtrl = null
      },
      onError(msg) {
        streamingContent.value = ''
        isStreaming.value = false
        streamCtrl = null
      },
      onClose() {
        isStreaming.value = false
        streamCtrl = null
      },
      onRetry() {
        streamingContent.value = ''
      }
    })
  }

  function startFeedback(id: number) {
    const userStore = useUserStore()
    if (!userStore.token) return
    streamingContent.value = ''
    isStreaming.value = true
    streamCtrl = connectSse({
      url: `/api/interviews/${id}/feedback`,
      token: userStore.token,
      onMessage(data) {
        streamingContent.value += data
      },
      onDone() {
        const msg: InterviewMessage = {
          id: Date.now(),
          sessionId: id,
          userId: 0,
          role: 'FEEDBACK',
          content: streamingContent.value,
          round: currentRound.value,
          questionIdx: currentQuestionIdx.value,
          createdAt: new Date().toISOString()
        }
        messages.value.push(msg)
        buildMessageGroups()
        streamingContent.value = ''
        isStreaming.value = false
        streamCtrl = null
        advanceState()
      },
      onError(msg) {
        streamingContent.value = ''
        isStreaming.value = false
        streamCtrl = null
      },
      onClose() {
        isStreaming.value = false
        streamCtrl = null
      },
      onRetry() {
        streamingContent.value = ''
      }
    })
  }

  function advanceState() {
    if (currentQuestionIdx.value < 9) {
      currentQuestionIdx.value++
      status.value = 'ASKING'
      answerSubmitted.value = false
    } else if (currentRound.value < 3) {
      currentRound.value++
      currentQuestionIdx.value = 0
      status.value = 'ASKING'
      answerSubmitted.value = false
    } else {
      status.value = 'DONE'
    }
  }

  function abortStream() {
    if (streamCtrl) {
      streamCtrl.abort()
      streamCtrl = null
    }
    isStreaming.value = false
    streamingContent.value = ''
  }

  function reset() {
    abortStream()
    sessionId.value = null
    status.value = ''
    currentRound.value = 0
    currentQuestionIdx.value = 0
    expireAt.value = ''
    messages.value = []
    messageGroups.value = []
    streamingContent.value = ''
    isStreaming.value = false
    answerSubmitted.value = false
    interviewReport.value = null
  }

  return {
    sessionId, status, effectiveStatus, currentRound, currentQuestionIdx,
    expireAt, isExpired, messages, messageGroups, streamingContent,
    isStreaming, answerSubmitted, interviewReport,
    start, restore, fetchSession, submitAnswer, pause, resumeSession,
    fetchReport, startStream, startFeedback, abortStream, reset,
    buildMessageGroups, checkAnswerSubmitted, advanceState
  }
})