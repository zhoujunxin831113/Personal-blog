<script setup lang="ts">
import type { ArticleListItem } from '@/types'
import ArticleCard from './ArticleCard.vue'
import EmptyState from '@/components/common/EmptyState.vue'

defineProps<{
  articles: ArticleListItem[]
  loading: boolean
  error: boolean
  /** 是否处于筛选/搜索状态，决定空态文案与按钮 */
  filtered: boolean
}>()

const emit = defineEmits<{
  (e: 'retry'): void
  (e: 'clear-filter'): void
  (e: 'go-write'): void
}>()
</script>

<template>
  <!-- 加载中：骨架卡片网格，不遮挡整体布局 -->
  <div
    v-if="loading"
    class="article-grid"
    aria-label="文章加载中"
  >
    <div
      v-for="n in 9"
      :key="n"
      class="article-skeleton"
    >
      <el-skeleton-item
        variant="rect"
        class="article-skeleton__cover"
      />
      <div class="article-skeleton__body">
        <el-skeleton-item
          variant="text"
          class="article-skeleton__line"
        />
        <el-skeleton-item
          variant="text"
          class="article-skeleton__line"
        />
        <el-skeleton-item
          variant="text"
          class="article-skeleton__meta"
        />
      </div>
    </div>
  </div>

  <!-- 请求失败：错误态 + 重试 -->
  <EmptyState
    v-else-if="error"
    text="文章加载失败，请检查网络后重试"
    action-text="重新加载"
    @action="emit('retry')"
  />

  <!-- 空数据：区分筛选空结果与全站无文章 -->
  <EmptyState
    v-else-if="articles.length === 0"
    :text="filtered ? '没有找到相关文章' : '还没有文章，去写第一篇'"
    :action-text="filtered ? '清空筛选' : '写文章'"
    @action="filtered ? emit('clear-filter') : emit('go-write')"
  />

  <!-- 正常列表 -->
  <div
    v-else
    class="article-grid"
  >
    <ArticleCard
      v-for="article in articles"
      :key="article.id"
      :article="article"
    />
  </div>
</template>

<style scoped>
.article-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: var(--space-4);
}

.article-skeleton {
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  overflow: hidden;
}

.article-skeleton__cover {
  width: 100%;
  aspect-ratio: 16 / 9;
}

.article-skeleton__body {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  padding: var(--space-3) var(--space-4) var(--space-4);
}

.article-skeleton__line {
  width: 100%;
  height: 16px;
}

.article-skeleton__meta {
  width: 50%;
  height: 14px;
  margin-top: var(--space-2);
}

/* 平板 2 列 */
@media (max-width: 1023px) {
  .article-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

/* 手机 1 列 */
@media (max-width: 767px) {
  .article-grid {
    grid-template-columns: 1fr;
  }
}
</style>
