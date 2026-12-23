import request from './request'
import type { PrepTask, PrepTaskCreateDto, PrepTaskUpdateDto } from '@/types'

export function listPrepTasks(): Promise<PrepTask[]> {
  return request.get('/prep-tasks')
}

export function createPrepTask(data: PrepTaskCreateDto): Promise<PrepTask> {
  return request.post('/prep-tasks', data)
}

export function updatePrepTask(id: number, data: PrepTaskUpdateDto): Promise<PrepTask> {
  return request.put(`/prep-tasks/${id}`, data)
}

export function deletePrepTask(id: number): Promise<void> {
  return request.delete(`/prep-tasks/${id}`)
}

export function createPrepTasksFromReport(reportId: number): Promise<PrepTask[]> {
  return request.post(`/prep-tasks/from-report/${reportId}`)
}
