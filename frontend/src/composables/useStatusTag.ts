import { computed } from 'vue'

const STATUS_MAP: Record<string, { type: string; text: string }> = {
  PENDING: { type: 'info', text: '等待中' },
  PARSING: { type: 'warning', text: '解析中...' },
  INDEXING: { type: 'warning', text: '索引中...' },
  RUNNING: { type: 'warning', text: '评估中' },
  DONE: { type: 'success', text: '已完成' },
  FAILED: { type: 'danger', text: '失败' },
  ASKING: { type: 'primary', text: '等待获取问题' },
  ANSWERING: { type: 'success', text: '等待答题' },
  PAUSED: { type: 'warning', text: '已暂停' },
  EXPIRED: { type: 'danger', text: '已过期' },
  IN_PROGRESS: { type: 'primary', text: '进行中' },
  FINISHED: { type: 'success', text: '已完成' }
}

export function useStatusTag(status: string) {
  const tagType = computed(() => STATUS_MAP[status]?.type || 'info')
  const tagText = computed(() => STATUS_MAP[status]?.text || status)

  return { tagType, tagText }
}