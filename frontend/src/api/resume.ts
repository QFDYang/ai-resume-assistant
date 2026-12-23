import request from './request'
import type { ResumeVo } from '@/types'

export function uploadResume(file: File): Promise<{ id: number; status: string }> {
  const formData = new FormData()
  formData.append('file', file)
  return request.post('/resumes', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

export function getResume(id: number): Promise<ResumeVo> {
  return request.get(`/resumes/${id}`)
}

export function listResumes(): Promise<ResumeVo[]> {
  return request.get('/resumes')
}

export function deleteResume(id: number): Promise<void> {
  return request.delete(`/resumes/${id}`)
}

export function reparseResume(id: number): Promise<{ id: number; status: string }> {
  return request.post(`/resumes/${id}/reparse`)
}

export function setDefaultResume(id: number): Promise<void> {
  return request.put(`/resumes/${id}/default`)
}