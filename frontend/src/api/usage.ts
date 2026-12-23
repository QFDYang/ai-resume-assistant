import request from './request'
import type { UsageStatsDto, UsageLog, Page } from '@/types'

export function getUsageStats(days: number = 30): Promise<UsageStatsDto[]> {
  return request.get('/usage/stats', { params: { days } })
}

export function getUsageList(page: number = 1, size: number = 20): Promise<Page<UsageLog>> {
  return request.get('/usage/list', { params: { page, size } })
}