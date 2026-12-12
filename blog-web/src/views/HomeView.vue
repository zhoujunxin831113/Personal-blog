<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { listArticles, listCategories } from '@/api/article'
import type { ArticleListItem, PageResult } from '@/types'
import { useUserStore } from '@/stores/user'
import SearchBox from '@/components/article/SearchBox.vue'
import CategoryFilter from '@/components/article/CategoryFilter.vue'
import ArticleList from '@/components/article/ArticleList.vue'
import Pagination from '@/components/article/Pagination.vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const PAGE_SIZE = 9

const articles = ref<ArticleListItem[]>([])
const total = ref(0)
const categories = ref<string[]>([])
const loading = ref(false)
const error = ref(false)

// URL query 是筛选状态的唯一数据源，保证刷新 / 分享 / 前进后退状态不丢
const currentPage = computed(() => Number(route.query.page) || 1)
const currentCategory = computed(() => (route.query.category as string) || '')
const currentKeyword = computed(() => (route.query.keyword as string) || '')
const filtered = computed(() => !!(currentCategory.value || currentKeyword.value))

function buildQuery() {
  return {
    page: currentPage.value,
    size: PAGE_SIZE,
    category: currentCategory.value || undefined,
    keyword: currentKeyword.value || undefined
  }
}

async function loadArticles(): Promise<void> {
  loading.value = true
  error.value = false
  try {
    const result: PageResult<ArticleListItem> = await listArticles(buildQuery())
    articles.value = result.list
    total.value = result.total
  } catch {
    // 拦截器已弹错误提示，这里切换到错误态供用户重试
    articles.value = []
    total.value = 0
    error.value = true
  } finally {
    loading.value = false
  }
}

async function loadCategories(): Promise<void> {
  try {
    categories.value = await listCategories()
  } catch {
    categories.value = []
  }
}

// 只更新需要变化的 query；分页/分类用 push 进入历史栈以支持前进后退，
// 搜索高频输入用 replace 避免污染历史栈
function updateQuery(
  patch: Record<string, string | number | undefined>,
  mode: 'push' | 'replace' = 'push'
): void {
  const next: Record<string, string> = {}
  const merged = { ...route.query, ...patch }
  for (const [key, value] of Object.entries(merged)) {
    if (value !== undefined && value !== '' && value !== 1) {
      next[key] = String(value)
    }
  }
  const location = { name: 'home' as const, query: next }
  if (mode === 'push') {
    router.push(location)
  } else {
    router.replace(location)
  }
}

function handleSearch(value: string): void {
  updateQuery({ keyword: value || undefined, page: undefined }, 'replace')
}

// 回车是用户明确提交动作，进入历史栈
function handleSubmit(value: string): void {
  updateQuery({ keyword: value || undefined, page: undefined }, 'push')
}

function handleClearSearch(): void {
  updateQuery({ keyword: undefined, page: undefined }, 'replace')
}

function handleCategoryChange(value: string): void {
  // 切分类重置到第 1 页
  updateQuery({ category: value || undefined, page: undefined })
}

function handlePageChange(value: number): void {
  updateQuery({ page: value })
}

function handleClearFilter(): void {
  router.replace({ name: 'home' })
}

function handleGoWrite(): void {
  if (userStore.isLogin) {
    router.push({ name: 'article-create' })
  } else {
    router.push({ name: 'login', query: { redirect: '/write' } })
  }
}

// query 变化（含浏览器前进/后退）自动重新加载
watch(
  () => route.query,
  () => {
    loadArticles()
  },
  { deep: true }
)

onMounted(() => {
  loadCategories()
  loadArticles()
})
</script>

<template>
  <div class="home">
    <section class="hero">
      <h1 class="hero__title">
        记录技术与生活
      </h1>
      <p class="hero__subtitle">
        一些关于代码、产品和阅读的碎碎念
      </p>
    </section>

    <SearchBox
      class="home__search"
      :model-value="currentKeyword"
      @search="handleSearch"
      @submit="handleSubmit"
      @clear="handleClearSearch"
    />

    <CategoryFilter
      class="home__filter"
      :categories="categories"
      :model-value="currentCategory"
      @change="handleCategoryChange"
    />

    <ArticleList
      class="home__list"
      :articles="articles"
      :loading="loading"
      :error="error"
      :filtered="filtered"
      @retry="loadArticles"
      @clear-filter="handleClearFilter"
      @go-write="handleGoWrite"
    />

    <Pagination
      :page="currentPage"
      :total="total"
      :size="PAGE_SIZE"
      @change="handlePageChange"
    />
  </div>
</template>

<style scoped>
.home {
  padding: var(--space-5) 0 var(--space-6);
}

.hero {
  padding: var(--space-5) 0;
}

.hero__title {
  margin: 0 0 var(--space-2);
  font-size: 32px;
  font-weight: 700;
  color: var(--color-text);
}

.hero__subtitle {
  margin: 0;
  font-size: 16px;
  color: var(--color-text-secondary);
}

.home__search {
  margin-bottom: var(--space-4);
}

.home__filter {
  margin-bottom: var(--space-4);
}

@media (max-width: 767px) {
  .hero {
    padding: var(--space-4) 0;
  }

  .hero__title {
    font-size: 24px;
  }

  .hero__subtitle {
    font-size: 15px;
  }
}
</style>
