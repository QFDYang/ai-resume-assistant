export function formatDateTime(iso: string): string {
  if (!iso) return ''
  const d = new Date(iso)
  const pad = (n: number) => n.toString().padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}

export function formatFileSize(bytes: number): string {
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`
}

export function formatCost(cost: number): string {
  if (cost === 0) return '¥0'
  if (cost < 0.01) return `¥${cost.toFixed(4)}`
  return `¥${cost.toFixed(2)}`
}

export function formatDuration(ms: number): string {
  if (ms < 1000) return `${ms}ms`
  return `${(ms / 1000).toFixed(1)}s`
}

export function formatRound(round: number): string {
  const names = ['', '基础', '原理', '架构']
  if (round >= 1 && round <= 3) return `第${round}轮-${names[round]}`
  return `第${round}轮`
}

export function formatTaskType(taskType: string): string {
  const map: Record<string, string> = {
    PARSE: '简历解析',
    ASSESS: '匹配评估',
    INTERVIEW: '模拟面试',
    INTERVIEW_REPORT: '面试报告',
    EMBED: '向量化'
  }
  return map[taskType] || taskType
}