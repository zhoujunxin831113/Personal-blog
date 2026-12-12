import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { login as loginApi, register as registerApi } from '@/api/auth'
import type { LoginPayload, RegisterPayload } from '@/api/auth'
import { getMyProfile } from '@/api/user'
import type { User } from '@/types'
import { clearToken, getToken, setToken } from '@/utils/token'

/**
 * 全局用户状态：token 持久化在 localStorage，用户信息内存态，刷新后由 fetchMe 恢复。
 */
export const useUserStore = defineStore('user', () => {
  const token = ref<string | null>(getToken())
  const currentUser = ref<User | null>(null)

  const isLogin = computed(() => !!token.value)
  /** 展示名：昵称优先，回退用户名 */
  const displayName = computed(
    () => currentUser.value?.nickname || currentUser.value?.username || ''
  )

  function setAuth(newToken: string, user: User): void {
    token.value = newToken
    currentUser.value = user
    setToken(newToken)
  }

  async function login(payload: LoginPayload): Promise<void> {
    const result = await loginApi(payload)
    setAuth(result.token, result.user)
  }

  async function register(payload: RegisterPayload): Promise<void> {
    const result = await registerApi(payload)
    setAuth(result.token, result.user)
  }

  /** 刷新页面后用 token 拉取当前用户，token 无效时拦截器会清理并跳登录 */
  async function fetchMe(): Promise<void> {
    if (!token.value) {
      return
    }
    try {
      currentUser.value = await getMyProfile()
    } catch {
      // 401 已由拦截器统一处理，这里兜底恢复未登录态
      logout()
    }
  }

  /** 退出：清 token + 用户信息 */
  function logout(): void {
    token.value = null
    currentUser.value = null
    clearToken()
  }

  return {
    token,
    currentUser,
    isLogin,
    displayName,
    login,
    register,
    fetchMe,
    logout
  }
})
