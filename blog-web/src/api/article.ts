import { request } from './request'
import type {
  ArticleDetail,
  ArticleListItem,
  ArticleQuery,
  ArticleSavePayload,
  PageResult,
  UploadResult,
  UserStats
} from '@/types'

/** 公开分页列表 */
export function listArticles(query: ArticleQuery) {
  return request<PageResult<ArticleListItem>>({
    url: '/articles',
    method: 'GET',
    params: query
  })
}

/** 我的文章（含草稿） */
export function listMyArticles(query: ArticleQuery) {
  return request<PageResult<ArticleListItem>>({
    url: '/articles/mine',
    method: 'GET',
    params: query
  })
}

/** 我的文章统计：文章数 + 总浏览量 */
export function getMyStats() {
  return request<UserStats>({
    url: '/articles/mine/stats',
    method: 'GET'
  })
}

/** 文章详情（浏览量 +1，草稿仅作者可见） */
export function getArticle(id: number) {
  return request<ArticleDetail>({
    url: `/articles/${id}`,
    method: 'GET'
  })
}

export function createArticle(payload: ArticleSavePayload) {
  return request<{ id: number }>({
    url: '/articles',
    method: 'POST',
    data: payload
  })
}

export function updateArticle(id: number, payload: ArticleSavePayload) {
  return request<void>({
    url: `/articles/${id}`,
    method: 'PUT',
    data: payload
  })
}

export function deleteArticle(id: number) {
  return request<void>({
    url: `/articles/${id}`,
    method: 'DELETE'
  })
}

/** 分类去重列表 */
export function listCategories() {
  return request<string[]>({
    url: '/categories',
    method: 'GET'
  })
}

/** 图片上传（multipart） */
export function uploadImage(file: File) {
  const formData = new FormData()
  formData.append('file', file)
  return request<UploadResult>({
    url: '/upload',
    method: 'POST',
    data: formData,
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}
