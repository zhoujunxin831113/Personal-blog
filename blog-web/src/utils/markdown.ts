import MarkdownIt from 'markdown-it'
import DOMPurify from 'dompurify'

// 全站唯一 Markdown 渲染入口：markdown-it 解析 -> DOMPurify 净化，详情页与编辑器预览共用
const markdown: MarkdownIt = new MarkdownIt({
  html: false,
  linkify: true,
  breaks: true,
  typographer: false
})

// 外链统一新窗口打开并带上安全属性，防止反向 tabnabbing
const defaultLinkRender =
  markdown.renderer.rules.link_open ||
  function (tokens, idx, options, _env, self): string {
    return self.renderToken(tokens, idx, options)
  }

markdown.renderer.rules.link_open = (tokens, idx, options, env, self): string => {
  const href = tokens[idx].attrGet('href') || ''
  if (/^https?:\/\//i.test(href)) {
    tokens[idx].attrSet('target', '_blank')
    tokens[idx].attrSet('rel', 'noopener noreferrer')
  }
  return defaultLinkRender(tokens, idx, options, env, self)
}

// DOMPurify 默认会剥离 target 属性，用 hook 为外链统一补回新窗口与安全 rel
DOMPurify.addHook('afterSanitizeAttributes', (node) => {
  if (node.tagName === 'A') {
    const href = node.getAttribute('href') || ''
    if (/^https?:\/\//i.test(href)) {
      node.setAttribute('target', '_blank')
      node.setAttribute('rel', 'noopener noreferrer')
    }
  }
})

/** 渲染 Markdown 为已净化的 HTML 字符串，供 v-html 使用 */
export function renderMarkdown(text: string): string {
  if (!text) {
    return ''
  }
  const rawHtml = markdown.render(text)
  return DOMPurify.sanitize(rawHtml)
}

export function createMarkdown(): MarkdownIt {
  return markdown
}
