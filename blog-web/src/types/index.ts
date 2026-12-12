// 全局类型定义：字段与后端 DTO/VO 严格对齐，禁止各组件自定义同名类型

/** 后端统一响应体 Result<T> */
export interface ApiResult<T = unknown> {
  code: number
  message: string
  data: T
}

/** 分页响应 PageResult<T> */
export interface PageResult<T> {
  list: T[]
  total: number
  page: number
  size: number
}

/** 用户视图 UserVO（不含 passwordHash） */
export interface User {
  id: number
  username: string
  email: string
  nickname: string | null
  avatar: string | null
  createdAt: string
}

/** 登录响应 LoginResponse */
export interface LoginResult {
  token: string
  user: User
}

/** 文章状态 */
export type ArticleStatus = 'draft' | 'published'

/** 文章列表项 ArticleListVO（不含完整正文） */
export interface ArticleListItem {
  id: number
  title: string
  summary: string | null
  cover: string | null
  category: string | null
  tags: string[] | null
  views: number
  createdAt: string
  authorName: string
  username: string
  status: ArticleStatus
}

/** 文章详情 ArticleDetailVO（含 Markdown 原文） */
export interface ArticleDetail {
  id: number
  authorId: number
  title: string
  content: string
  cover: string | null
  category: string | null
  tags: string[] | null
  status: ArticleStatus
  views: number
  createdAt: string
  updatedAt: string
  authorName: string
  username: string
  authorAvatar: string | null
}

/** 新建/编辑文章请求 ArticleSaveRequest */
export interface ArticleSavePayload {
  title: string
  content: string
  cover?: string | null
  category?: string | null
  tags?: string[]
  status?: ArticleStatus
}

/** 文章列表查询参数 */
export interface ArticleQuery {
  page?: number
  size?: number
  category?: string
  keyword?: string
}

/** 上传响应 */
export interface UploadResult {
  url: string
}

/** 个人中心文章统计 ArticleStatsVO */
export interface UserStats {
  articleCount: number
  totalViews: number
}
