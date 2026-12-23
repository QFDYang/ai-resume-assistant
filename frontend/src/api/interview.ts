import request from './request'
import type { InterviewStartDto, InterviewSessionVo, InterviewMessage, AnswerDto, InterviewReport } from '@/types'

export function startInterview(data: InterviewStartDto): Promise<{ id: number; status: string }> {
  return request.post('/interviews', data)
}

export function getSession(id: number): Promise<InterviewSessionVo> {
  return request.get(`/interviews/${id}`)
}

export function getMessages(id: number): Promise<InterviewMessage[]> {
  return request.get(`/interviews/${id}/messages`)
}

export function submitAnswer(id: number, data: AnswerDto): Promise<{ status: string }> {
  return request.post(`/interviews/${id}/answer`, data)
}

export function getInterviewReport(id: number): Promise<InterviewReport> {
  return request.get(`/interviews/${id}/report`)
}

export function pauseInterview(id: number): Promise<{ status: string }> {
  return request.post(`/interviews/${id}/pause`)
}

export function resumeInterview(id: number): Promise<{ status: string }> {
  return request.post(`/interviews/${id}/resume`)
}