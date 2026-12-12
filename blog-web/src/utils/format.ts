import dayjs from 'dayjs'

/** 日期统一格式：2026-12-10 14:30 */
export function formatDateTime(value: string | null | undefined): string {
  if (!value) {
    return ''
  }
  return dayjs(value).format('YYYY-MM-DD HH:mm')
}

/** 仅日期：2026-12-10 */
export function formatDate(value: string | null | undefined): string {
  if (!value) {
    return ''
  }
  return dayjs(value).format('YYYY-MM-DD')
}

/** 浏览量简写：1200 -> 1.2k，不足千原样返回 */
export function formatViews(views: number): string {
  if (views < 1000) {
    return String(views)
  }
  return (views / 1000).toFixed(1).replace(/\.0$/, '') + 'k'
}

/** 相对时间：x 分钟前 / x 小时前 / x 天前，超过 30 天回退为日期 */
export function formatRelative(value: string | null | undefined): string {
  if (!value) {
    return ''
  }
  const target = dayjs(value)
  const diffMinutes = dayjs().diff(target, 'minute')
  if (diffMinutes < 1) {
    return '刚刚'
  }
  if (diffMinutes < 60) {
    return `${diffMinutes} 分钟前`
  }
  const diffHours = dayjs().diff(target, 'hour')
  if (diffHours < 24) {
    return `${diffHours} 小时前`
  }
  const diffDays = dayjs().diff(target, 'day')
  if (diffDays < 30) {
    return `${diffDays} 天前`
  }
  return formatDate(value)
}

/** 摘要截断，超出 maxLen 补省略号 */
export function truncate(text: string | null | undefined, maxLen = 120): string {
  if (!text) {
    return ''
  }
  return text.length > maxLen ? text.slice(0, maxLen) + '…' : text
}
