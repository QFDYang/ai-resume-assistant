import request from './request'
import type { ApiKeyDto, ConfigResponse } from '@/types'

export function getConfig(): Promise<ConfigResponse> {
  return request.get('/config')
}

export function updateConfig(data: ApiKeyDto): Promise<{ hasKey: boolean }> {
  return request.put('/config', data)
}