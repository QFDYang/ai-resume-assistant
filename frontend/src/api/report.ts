import request from './request'
import type { ReportCreateDto, AssessmentReportVo } from '@/types'

export function createReport(data: ReportCreateDto): Promise<{ id: number; status: string }> {
  return request.post('/reports', data)
}

export function getReport(id: number): Promise<AssessmentReportVo> {
  return request.get(`/reports/${id}`)
}

export function listReports(resumeId: number): Promise<AssessmentReportVo[]> {
  return request.get('/reports', { params: { resumeId } })
}

export function deleteReport(id: number): Promise<void> {
  return request.delete(`/reports/${id}`)
}