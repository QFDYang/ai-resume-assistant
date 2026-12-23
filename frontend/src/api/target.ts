import request from './request'
import type { TargetDto, JobTarget } from '@/types'

export function addTarget(rid: number, data: TargetDto): Promise<number> {
  return request.post(`/resumes/${rid}/targets`, data)
}

export function listTargets(rid: number): Promise<JobTarget[]> {
  return request.get(`/resumes/${rid}/targets`)
}

export function getTarget(rid: number, tid: number): Promise<JobTarget> {
  return request.get(`/resumes/${rid}/targets/${tid}`)
}

export function updateTarget(rid: number, tid: number, data: TargetDto): Promise<void> {
  return request.put(`/resumes/${rid}/targets/${tid}`, data)
}

export function deleteTarget(rid: number, tid: number): Promise<void> {
  return request.delete(`/resumes/${rid}/targets/${tid}`)
}