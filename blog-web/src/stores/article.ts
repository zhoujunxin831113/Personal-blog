import { defineStore } from 'pinia'
import { ref } from 'vue'

/**
 * 首页列表的查询状态独立成 store：
 * 从详情页返回首页时保留页码 / 分类 / 关键词，不随组件卸载丢失。
 */
export const useArticleStore = defineStore('article', () => {
  const page = ref(1)
  const size = ref(9)
  const category = ref('')
  const keyword = ref('')

  function setPage(value: number): void {
    page.value = value
  }

  function setCategory(value: string): void {
    category.value = value
    page.value = 1
  }

  function setKeyword(value: string): void {
    keyword.value = value
    page.value = 1
  }

  function reset(): void {
    page.value = 1
    category.value = ''
    keyword.value = ''
  }

  return {
    page,
    size,
    category,
    keyword,
    setPage,
    setCategory,
    setKeyword,
    reset
  }
})
