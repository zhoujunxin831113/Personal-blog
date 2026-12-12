import { request } from './request'
import type { User } from '@/types'

export interface UpdateProfilePayload {
  nickname?: string | null
  avatar?: string | null
  email?: string
}

export function getMyProfile() {
  return request<User>({
    url: '/users/me',
    method: 'GET'
  })
}

export function updateMyProfile(payload: UpdateProfilePayload) {
  return request<User>({
    url: '/users/me',
    method: 'PUT',
    data: payload,
    // 邮箱冲突 409 内联到邮箱字段下方，跳过全局弹窗
    skipErrorMessage: true
  })
}
