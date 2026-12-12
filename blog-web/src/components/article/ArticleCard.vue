<script setup lang="ts">
import { computed } from 'vue'
import { View } from '@element-plus/icons-vue'
import type { ArticleListItem } from '@/types'
import { formatDate, formatViews, truncate } from '@/utils/format'

const props = defineProps<{
  article: ArticleListItem
}>()

// 无封面时用标题首字做占位
const placeholderChar = computed(() => props.article.title.charAt(0).toUpperCase())
const summaryText = computed(() => truncate(props.article.summary, 120))
</script>

<template>
  <router-link
    :to="{ name: 'article-detail', params: { id: article.id } }"
    class="article-card"
  >
    <div class="article-card__cover">
      <img
        v-if="article.cover"
        :src="article.cover"
        :alt="article.title"
        class="article-card__img"
        loading="lazy"
      >
      <div
        v-else
        class="article-card__placeholder"
        aria-hidden="true"
      >
        {{ placeholderChar }}
      </div>
    </div>

    <div class="article-card__body">
      <h3
        class="article-card__title"
        :title="article.title"
      >
        {{ article.title }}
      </h3>
      <p class="article-card__summary">
        {{ summaryText || '暂无摘要' }}
      </p>

      <div class="article-card__meta">
        <span
          v-if="article.category"
          class="article-card__category"
        >
          {{ article.category }}
        </span>
        <span class="article-card__date">{{ formatDate(article.createdAt) }}</span>
        <span class="article-card__views">
          <el-icon :size="14"><View /></el-icon>
          {{ formatViews(article.views) }}
        </span>
      </div>
    </div>
  </router-link>
</template>

<style scoped>
.article-card {
  display: flex;
  flex-direction: column;
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  overflow: hidden;
  text-decoration: none;
  color: inherit;
  transition: transform 160ms ease, box-shadow 160ms ease;
}

.article-card:hover {
  transform: translateY(-2px);
  box-shadow: var(--shadow-hover);
}

.article-card__cover {
  position: relative;
  width: 100%;
  aspect-ratio: 16 / 9;
  overflow: hidden;
}

.article-card__img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

/* 无封面：主色浅色渐变 + 首字占位 */
.article-card__placeholder {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 40px;
  font-weight: 700;
  color: var(--color-primary);
  background: linear-gradient(
    135deg,
    var(--color-primary-light),
    var(--color-surface)
  );
}

.article-card__body {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  padding: var(--space-3) var(--space-4) var(--space-4);
  flex: 1;
}

.article-card__title {
  margin: 0;
  font-size: 16px;
  font-weight: 700;
  line-height: 1.5;
  color: var(--color-text);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  transition: color 160ms ease;
}

.article-card:hover .article-card__title {
  color: var(--color-primary);
}

.article-card__summary {
  margin: 0;
  font-size: 13px;
  line-height: 1.6;
  color: var(--color-text-secondary);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.article-card__meta {
  margin-top: auto;
  padding-top: var(--space-2);
  display: flex;
  align-items: center;
  gap: var(--space-2);
  font-size: 12px;
  color: var(--color-text-secondary);
}

.article-card__category {
  padding: 2px 8px;
  border-radius: var(--radius-sm);
  background: var(--color-primary-light);
  color: var(--color-primary);
  font-size: 12px;
  white-space: nowrap;
}

.article-card__date {
  white-space: nowrap;
}

.article-card__views {
  margin-left: auto;
  display: inline-flex;
  align-items: center;
  gap: 2px;
  white-space: nowrap;
}

/* 触控区不小于 44px */
@media (max-width: 767px) {
  .article-card__meta {
    min-height: 44px;
  }
}
</style>
