// 前端校验规则，与后端 jakarta 约束保持一致，先拦一层再发请求

/** 用户名：4-20 位字母、数字或下划线（后端 ^[a-zA-Z0-9_]{4,20}$） */
export const USERNAME_PATTERN = /^[a-zA-Z0-9_]{4,20}$/

/** 密码长度 6-20（后端 @Size(min=6,max=20)） */
export function isPasswordValid(password: string): boolean {
  return password.length >= 6 && password.length <= 20
}

/** 邮箱格式，使用浏览器原生 Email 正则近似，后端再做权威校验 */
export const EMAIL_PATTERN = /^[\w.+-]+@[\w-]+(\.[\w-]+)+$/

export function isEmailValid(email: string): boolean {
  return EMAIL_PATTERN.test(email)
}

export function isUsernameValid(username: string): boolean {
  return USERNAME_PATTERN.test(username)
}

/** 昵称最长 20 字 */
export function isNicknameValid(nickname: string): boolean {
  return nickname.length > 0 && nickname.length <= 20
}

/** 头像地址：http(s):// 或 /uploads/ 开头，最长 500 字符 */
export function isAvatarValid(avatar: string): boolean {
  if (avatar.length > 500) {
    return false
  }
  return /^https?:\/\//.test(avatar) || avatar.startsWith('/uploads/')
}

/** 注册/登录表单校验，返回中文错误文案；通过返回空字符串 */
export function validateUsername(username: string): string {
  if (!username) {
    return '用户名不能为空'
  }
  if (!USERNAME_PATTERN.test(username)) {
    return '用户名需为4-20位字母、数字或下划线'
  }
  return ''
}

export function validatePassword(password: string): string {
  if (!password) {
    return '密码不能为空'
  }
  if (!isPasswordValid(password)) {
    return '密码长度需为6-20位'
  }
  return ''
}

export function validateEmail(email: string): string {
  if (!email) {
    return '邮箱不能为空'
  }
  if (!isEmailValid(email)) {
    return '邮箱格式不正确'
  }
  return ''
}
