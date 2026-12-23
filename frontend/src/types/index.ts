// ===== 统一响应 =====
export interface R<T> {
  code: number
  msg: string
  data: T
}

// ===== 认证 =====
export interface LoginDto {
  username: string
  password: string
}
export interface RegisterDto {
  username: string
  password: string
  email: string
}
export interface UserVo {
  id: number
  username: string
  email: string
  role: string
}
export interface LoginResult {
  token: string
  user: UserVo
}

// ===== 简历 =====
export interface ResumeVo {
  id: number
  filename: string
  mimeType: string
  rawText?: string
  parsedJson?: string
  parseStatus: string
  parseError?: string
  isDefault: boolean
  createdAt: string
  updatedAt: string
}
export interface ResumeSchema {
  name?: string
  phone?: string
  email?: string
  summary?: string
  skills?: string[]
  workExperience?: WorkExperience[]
  education?: Education[]
  projects?: string[]
}
export interface WorkExperience {
  company?: string
  position?: string
  startDate?: string
  endDate?: string
  description?: string
}
export interface Education {
  school?: string
  degree?: string
  major?: string
  startDate?: string
  endDate?: string
}

// ===== 目标职位 =====
export interface TargetDto {
  title: string
  company?: string
  jdText: string
}
export interface JobTarget {
  id: number
  resumeId: number
  userId: number
  title: string
  company: string
  jdText: string
  createdAt: string
  updatedAt: string
}

export type ApplicationStage = 'SAVED' | 'APPLIED' | 'ASSESSMENT' | 'INTERVIEW' | 'OFFER' | 'REJECTED' | 'WITHDRAWN'
export interface ApplicationVo {
  id: number
  targetId: number
  resumeId: number
  title: string
  company?: string
  stage: ApplicationStage
  appliedAt?: string | null
  nextActionAt?: string | null
  notes?: string | null
  createdAt: string
  updatedAt: string
}
export interface ApplicationUpdateDto {
  stage: ApplicationStage
  appliedAt?: string | null
  nextActionAt?: string | null
  notes?: string | null
}

export type PrepTaskStatus = 'TODO' | 'IN_PROGRESS' | 'DONE'
export interface PrepTask {
  id: number
  userId: number
  targetId?: number | null
  sourceReportId?: number | null
  title: string
  description?: string | null
  status: PrepTaskStatus
  dueDate?: string | null
  createdAt: string
  updatedAt: string
}
export interface PrepTaskCreateDto {
  targetId?: number | null
  title: string
  description?: string | null
  dueDate?: string | null
}
export interface PrepTaskUpdateDto {
  title: string
  description?: string | null
  status: PrepTaskStatus
  dueDate?: string | null
}

// ===== 评估报告 =====
export interface ReportCreateDto {
  resumeId: number
  targetId: number
}
export interface AssessmentReportVo {
  id: number
  resumeId: number
  targetId: number
  score: number
  matchJson: string
  status: string
  isFallback: boolean
  createdAt: string
  updatedAt: string
}
export interface ReportSchema {
  score?: number
  matrix?: SkillMatch[]
  highlights?: string[]
  gaps?: string[]
}
export interface SkillMatch {
  skill?: string
  matched?: boolean
  resumeLevel?: string
  jdLevel?: string
}

// ===== 面试 =====
export interface InterviewStartDto {
  targetId: number
}
export interface InterviewSessionVo {
  id: number
  currentRound: number
  currentQuestionIdx: number
  status: string
  expireAt: string
  createdAt: string
}
export interface AnswerDto {
  answer: string
}
export interface InterviewMessage {
  id: number
  sessionId: number
  userId: number
  role: string
  content: string
  round: number
  questionIdx: number
  createdAt: string
}
export interface InterviewReport {
  id: number
  sessionId: number
  userId: number
  roundsJson: string
  totalScore: number
  advice: string
  createdAt: string
}
export interface InterviewReportSchema {
  totalScore: number
  advice: string
}

// ===== 知识库 =====
export interface KbDoc {
  id: number
  userId: number
  filename: string
  status: string
  chunkCount: number
  createdAt: string
}

// ===== 配置 =====
export interface ApiKeyDto {
  apiKey: string
  baseUrl?: string
}
export interface ConfigResponse {
  provider: string
  hasKey: boolean
  baseUrl: string
}

// ===== 用量 =====
export interface UsageStatsDto {
  date: string
  totalCalls: number
  totalInputTokens: number
  totalOutputTokens: number
  totalCost: number
}
export interface UsageLog {
  id: number
  userId: number
  model: string
  taskType: string
  inputTokens: number
  outputTokens: number
  durationMs: number
  createdAt: string
}
export interface Page<T> {
  records: T[]
  total: number
  current: number
  size: number
}

// ===== 面试消息分组（前端展示用） =====
export interface MessageGroup {
  round: number
  questionIdx: number
  question?: InterviewMessage
  answer?: InterviewMessage
  feedback?: InterviewMessage
}

// ===== 面包屑 =====
export interface BreadcrumbItem {
  title: string
  path?: string
}