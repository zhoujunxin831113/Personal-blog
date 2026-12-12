import axios, {
  type AxiosRequestConfig,
  type AxiosResponse,
  type InternalAxiosRequestConfig
} from 'axios'
import type { ApiResult } from '@/types'
import { clearToken, getToken } from '@/utils/token'
import router from '@/router'

/** 业务请求配置：skipErrorMessage 跳过全局错误弹窗，交由调用方做字段内联错误（如 409 冲突） */
export interface AppRequestConfig extends AxiosRequestConfig {
  skipErrorMessage?: boolean
}

const service = axios.create({
  baseURL: import.meta.env.VITE_API_BASE,
  timeout: 10000
})

// 请求拦截器：注入 JWT
service.interceptors.request.use((config: InternalAxiosRequestConfig) => {
  const token = getToken()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

// 响应拦截器：拆包 Result，统一错误提示；HTTP 恒 200，业务码看 body.code
// 运行时直接返回 body.data，类型上通过包装函数表达“响应已被拆包”
service.interceptors.response.use(
  ((response: AxiosResponse<ApiResult>) => {
    const body = response.data
    if (body.code === 200) {
      return body.data
    }
    if (body.code === 401) {
      handleUnauthorized(body.message)
      return Promise.reject(new Error(body.message))
    }
    const skipErrorMessage = (response.config as AppRequestConfig).skipErrorMessage === true
    if (!skipErrorMessage) {
      ElMessage.error(body.message || '请求失败')
    }
    return Promise.reject(new Error(body.message || '请求失败'))
  }) as (response: AxiosResponse) => AxiosResponse,
  (error) => {
    // 网络层异常 / HTTP 非 2xx（正常后端不会走到这里，兜底处理）
    const status = error.response?.status
    if (status === 401) {
      handleUnauthorized('登录已过期，请重新登录')
    } else if (error.code === 'ECONNABORTED' || !error.response) {
      ElMessage.error('网络异常，请稍后重试')
    } else {
      ElMessage.error(error.response?.data?.message || '网络异常，请稍后重试')
    }
    return Promise.reject(error)
  }
)

// 401 只提示一次：清 token、提示、带 redirect 跳登录，已在登录页则不重复跳转
function handleUnauthorized(message: string): void {
  clearToken()
  ElMessage.error(message || '登录已过期，请重新登录')
  const current = router.currentRoute.value
  if (current.name !== 'login') {
    router.replace({
      name: 'login',
      query: current.fullPath && current.fullPath !== '/' ? { redirect: current.fullPath } : {}
    })
  }
}

/**
 * 拦截器已拆包，对外方法直接返回业务数据 T。
 * axios 类型默认按 AxiosResponse 推断，运行时拦截器已返回 data，边界处断言一次。
 */
export function request<T>(config: AppRequestConfig): Promise<T> {
  return service.request(config) as Promise<T>
}

export default service
