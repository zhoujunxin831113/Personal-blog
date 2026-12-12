import { request } from './request'
import type { LoginResult } from '@/types'

export interface LoginPayload {
  username: string
  password: string
}

export interface RegisterPayload {
  username: string
  email: string
  password: string
}

export function login(payload: LoginPayload) {
  return request<LoginResult>({
    url: '/auth/login',
    method: 'POST',
    data: payload
  })
}

export function register(payload: RegisterPayload) {
  return request<LoginResult>({
    url: '/auth/register',
    method: 'POST',
    data: payload,
    // 409 冲突需内联到用户名/邮箱字段下方，跳过全局弹窗
    skipErrorMessage: true
  })
}
