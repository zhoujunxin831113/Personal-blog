<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft, Delete, Edit, View } from '@element-plus/icons-vue'
import { deleteArticle, getArticle } from '@/api/article'
import type { ArticleDetail } from '@/types'
import { useUserStore } from '@/stores/user'
import { formatDate, formatViews } from '@/utils/format'
import MarkdownViewer from '@/components/article/MarkdownViewer.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import ConfirmDialog from '@/components/common/ConfirmDialog.vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const article = ref<ArticleDetail | null>(null)
const loading = ref(true)
const loadError = ref(false)
const deleteVisible = ref(false)
const deleting = ref(false)

const articleId = computed(() => Number(route.params.id))
const isAuthor = computed(
  () => !!article.value && userStore.currentUser?.id === article.value.authorId
)

async function loadDetail(): Promise<void> {
  loading.value = true
  loadError.value = false
  try {
    article.value = await getArticle(articleId.value)
  } catch {
    // 不存在 / 已删除 / 非本人草稿：后端按 404 语义返回，统一展示文章不存在
    article.value = null
    loadError.value = true
  } finally {
    loading.value = false
  }
}

function goBack(): void {
  router.push({ name: 'home' })
}

function handleEdit(): void {
  if (!article.value) {
    return
  }
  router.push({
    name: 'article-edit',
    params: { id: article.value.id }
  })
}

async function confirmDelete(): Promise<void> {
  if (!article.value) {
    return
  }
  deleting.value = true
  try {
    await deleteArticle(article.value.id)
    deleteVisible.value = false
    ElMessage.success('文章已删除')
    router.push({ name: 'home' })
  } catch {
    // 拦截器已提示错误，保留弹窗供重试
  } finally {
    deleting.value = false
  }
}

onMounted(loadDetail)
</script>

<template>
  <div class="detail">
    <!-- 加载骨架 -->
    <div
      v-if="loading"
      class="detail__loading"
      aria-label="文章加载中"
    >
      <el-skeleton-item
        variant="text"
        class="detail__loading-title"
      />
      <el-skeleton-item
        variant="text"
        class="detail__loading-meta"
      />
      <el-skeleton-item
        v-for="n in 6"
        :key="n"
        variant="text"
        class="detail__loading-line"
      />
    </div>

    <!-- 不存在 / 已删除 / 无权限草稿 -->
    <EmptyState
      v-else-if="loadError || !article"
      text="文章不存在或已被删除"
      action-text="返回首页"
      @action="goBack"
    />

    <article
      v-else
      class="detail__article"
    >
      <h1 class="detail__title">
        {{ article.title }}
      </h1>

      <div class="detail__meta">
        <span>{{ formatDate(article.createdAt) }}</span>
        <template v-if="article.category">
          <span class="detail__meta-dot">·</span>
          <span>{{ article.category }}</span>
        </template>
        <span class="detail__meta-dot">·</span>
        <span class="detail__views">
          <el-icon :size="14"><View /></el-icon>
          {{ formatViews(article.views) }} 次
        </span>
      </div>

      <ul
        v-if="article.tags && article.tags.length"
        class="detail__tags"
      >
        <li
          v-for="tag in article.tags"
          :key="tag"
          class="detail__tag"
        >
          {{ tag }}
        </li>
      </ul>

      <img
        v-if="article.cover"
        :src="article.cover"
        :alt="article.title"
        class="detail__cover"
      >

      <MarkdownViewer :content="article.content" />

      <div class="detail__footer">
        <el-button
          :icon="ArrowLeft"
          @click="goBack"
        >
          返回列表
        </el-button>
        <div
          v-if="isAuthor"
          class="detail__actions"
        >
          <el-button
            type="primary"
            :icon="Edit"
            @click="handleEdit"
          >
            编辑
          </el-button>
          <el-button
            type="danger"
            :icon="Delete"
            @click="deleteVisible = true"
          >
            删除
          </el-button>
        </div>
      </div>
    </article>

    <ConfirmDialog
      v-model="deleteVisible"
      title="删除文章"
      content="删除后不可恢复，确定删除？"
      confirm-text="确定删除"
      :loading="deleting"
      @confirm="confirmDelete"
    />
  </div>
</template>

<style scoped>
.detail {
  padding: var(--space-5) 0 var(--space-6);
}

.detail__article {
  max-width: 760px;
  margin: 0 auto;
}

.detail__title {
  margin: 0 0 var(--space-3);
  font-size: 32px;
  font-weight: 700;
  line-height: 1.4;
  color: var(--color-text);
}

.detail__meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: var(--space-1);
  font-size: 14px;
  color: var(--color-text-secondary);
}

.detail__meta-dot {
  margin: 0 var(--space-1);
}

.detail__views {
  display: inline-flex;
  align-items: center;
  gap: 2px;
}

.detail__tags {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
  margin: var(--space-3) 0;
  padding: 0;
  list-style: none;
}

.detail__tag {
  padding: 2px 10px;
  font-size: 13px;
  color: var(--color-primary);
  background: var(--color-primary-light);
  border-radius: var(--radius-sm);
}

.detail__cover {
  width: 100%;
  margin: var(--space-4) 0;
  border-radius: var(--radius-md);
}

.detail__footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: var(--space-6);
  padding-top: var(--space-4);
  border-top: 1px solid var(--color-border);
}

.detail__actions {
  display: flex;
  gap: var(--space-2);
}

.detail__loading {
  max-width: 760px;
  margin: 0 auto;
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
}

.detail__loading-title {
  width: 70%;
  height: 36px;
}

.detail__loading-meta {
  width: 40%;
  height: 16px;
}

.detail__loading-line {
  width: 100%;
  height: 16px;
}

@media (max-width: 767px) {
  .detail__title {
    font-size: 24px;
  }

  .detail__footer {
    flex-direction: column;
    align-items: stretch;
    gap: var(--space-3);
  }

  .detail__actions {
    justify-content: stretch;
  }

  .detail__actions .el-button {
    flex: 1;
  }
}
</style>
