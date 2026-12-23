import request from './request'
import type { LoginDto, RegisterDto, LoginResult, UserVo } from '@/types'

export function register(data: RegisterDto): Promise<number> {
  return request.post('/auth/register', data)
}

export function login(data: LoginDto): Promise<LoginResult> {
  return request.post('/auth/login', data)
}

export function me(): Promise<UserVo> {
  return request.get('/auth/me')
}