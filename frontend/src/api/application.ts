import request from './request'
import type { ApplicationUpdateDto, ApplicationVo } from '@/types'

export function listApplications(): Promise<ApplicationVo[]> {
  return request.get('/applications')
}

export function addApplication(targetId: number): Promise<ApplicationVo> {
  return request.post('/applications', { targetId })
}

export function updateApplication(id: number, data: ApplicationUpdateDto): Promise<ApplicationVo> {
  return request.put(`/applications/${id}`, data)
}

export function deleteApplication(id: number): Promise<void> {
  return request.delete(`/applications/${id}`)
}
