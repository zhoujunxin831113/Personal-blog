// token 统一走 localStorage，key 集中管理，禁止组件直接操作 localStorage
const TOKEN_KEY = 'blog.token'

export function getToken(): string | null {
  try {
    return localStorage.getItem(TOKEN_KEY)
  } catch {
    return null
  }
}

export function setToken(token: string): void {
  try {
    localStorage.setItem(TOKEN_KEY, token)
  } catch {
    // 隐私模式 / 存储已满等场景静默失败，内存态仍可维持本次会话
  }
}

export function clearToken(): void {
  try {
    localStorage.removeItem(TOKEN_KEY)
  } catch {
    // 忽略
  }
}
