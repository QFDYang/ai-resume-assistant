import request from './request'
import type { KbDoc } from '@/types'

export function uploadKbDoc(file: File): Promise<number> {
  const formData = new FormData()
  formData.append('file', file)
  return request.post('/kb/docs', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

export function listKbDocs(): Promise<KbDoc[]> {
  return request.get('/kb/docs')
}

export function getKbDoc(id: number): Promise<KbDoc> {
  return request.get(`/kb/docs/${id}`)
}

export function deleteKbDoc(id: number): Promise<void> {
  return request.delete(`/kb/docs/${id}`)
}