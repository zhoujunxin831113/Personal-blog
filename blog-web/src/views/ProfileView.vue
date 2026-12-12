<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import type { FormInstance, FormRules } from 'element-plus'
import ConfirmDialog from '@/components/common/ConfirmDialog.vue'
import {
  deleteArticle,
  getMyStats,
  listMyArticles
} from '@/api/article'
import { updateMyProfile } from '@/api/user'
import { useUserStore } from '@/stores/user'
import type { ArticleListItem, UserStats } from '@/types'
import { formatDate, formatViews } from '@/utils/format'
import { isAvatarValid, validateEmail } from '@/utils/validate'

const PAGE_SIZE = 10

const router = useRouter()
const userStore = useUserStore()

const profile = computed(() => userStore.currentUser)
const displayName = computed(() => userStore.displayName)
const avatarLetter = computed(() => displayName.value.charAt(0).toUpperCase())

// 我的文章列表
const articles = ref<ArticleListItem[]>([])
const total = ref(0)
const page = ref(1)
const listLoading = ref(false)

// 资料卡统计
const stats = ref<UserStats>({ articleCount: 0, totalViews: 0 })

// 删除确认
const deleteVisible = ref(false)
const deleting = ref(false)
const deleteTarget = ref<ArticleListItem | null>(null)

// 编辑资料
const editVisible = ref(false)
const saving = ref(false)
const editFormRef = ref<FormInstance>()
const editForm = reactive({
  nickname: '',
  email: '',
  avatar: ''
})
const emailServerError = ref('')

type ValidatorCallback = (error?: Error) => void

const editRules: FormRules = {
  nickname: [
    {
      trigger: 'blur',
      validator: (_rule: unknown, value: unknown, callback: ValidatorCallback): void => {
        const nickname = typeof value === 'string' ? value.trim() : ''
        if (nickname.length > 20) {
          callback(new Error('昵称最长20字'))
          return
        }
        callback()
      }
    }
  ],
  email: [
    {
      trigger: 'blur',
      validator: (_rule: unknown, value: unknown, callback: ValidatorCallback): void => {
        const message = validateEmail(typeof value === 'string' ? value : '')
        callback(message ? new Error(message) : undefined)
      }
    }
  ],
  avatar: [
    {
      trigger: 'blur',
      validator: (_rule: unknown, value: unknown, callback: ValidatorCallback): void => {
        const avatar = typeof value === 'string' ? value.trim() : ''
        if (avatar && !isAvatarValid(avatar)) {
          callback(new Error('头像地址需以 http(s):// 或 /uploads/ 开头，且不超过500字符'))
          return
        }
        callback()
      }
    }
  ]
}

async function loadArticles(): Promise<void> {
  listLoading.value = true
  try {
    const result = await listMyArticles({ page: page.value, size: PAGE_SIZE })
    articles.value = result.list
    total.value = result.total
  } catch {
    articles.value = []
    total.value = 0
  } finally {
    listLoading.value = false
  }
}

async function loadStats(): Promise<void> {
  try {
    stats.value = await getMyStats()
  } catch {
    stats.value = { articleCount: 0, totalViews: 0 }
  }
}

function handlePageChange(value: number): void {
  page.value = value
  loadArticles()
}

function goWrite(): void {
  router.push({ name: 'article-create' })
}

function goEdit(article: ArticleListItem): void {
  router.push({ name: 'article-edit', params: { id: article.id } })
}

function askDelete(article: ArticleListItem): void {
  deleteTarget.value = article
  deleteVisible.value = true
}

async function confirmDelete(): Promise<void> {
  if (!deleteTarget.value) {
    return
  }
  deleting.value = true
  try {
    await deleteArticle(deleteTarget.value.id)
    ElMessage.success('删除成功')
    deleteVisible.value = false
    // 当前页删空且不是第一页时回退一页，避免停在空页
    if (articles.value.length === 1 && page.value > 1) {
      page.value -= 1
    }
    await Promise.all([loadArticles(), loadStats()])
  } catch {
    // 错误提示由拦截器统一处理
  } finally {
    deleting.value = false
  }
}

function openEditDialog(): void {
  const user = userStore.currentUser
  if (!user) {
    return
  }
  editForm.nickname = user.nickname ?? ''
  editForm.email = user.email
  editForm.avatar = user.avatar ?? ''
  emailServerError.value = ''
  editVisible.value = true
  editFormRef.value?.clearValidate()
}

async function saveProfile(): Promise<void> {
  if (!editFormRef.value) {
    return
  }
  const valid = await editFormRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }
  saving.value = true
  try {
    const updated = await updateMyProfile({
      nickname: editForm.nickname.trim() || null,
      email: editForm.email.trim(),
      avatar: editForm.avatar.trim() || null
    })
    userStore.currentUser = updated
    ElMessage.success('资料更新成功')
    editVisible.value = false
  } catch (error) {
    const message = error instanceof Error ? error.message : '保存失败，请稍后重试'
    // 邮箱冲突 409 内联到邮箱字段；其余错误走全局提示
    if (message.includes('邮箱')) {
      emailServerError.value = message
    } else {
      ElMessage.error(message)
    }
  } finally {
    saving.value = false
  }
}

function statusTagType(status: ArticleListItem['status']): 'success' | 'info' {
  return status === 'published' ? 'success' : 'info'
}

onMounted(async () => {
  // 刷新场景下 App.vue 的 fetchMe 可能尚未完成，兜底确保资料就绪
  if (userStore.isLogin && !userStore.currentUser) {
    await userStore.fetchMe()
  }
  await Promise.all([loadArticles(), loadStats()])
})
</script>

<template>
  <div
    v-if="profile"
    class="profile-page"
  >
    <aside class="profile-sidebar">
      <div class="profile-card">
        <el-avatar
          :size="80"
          :src="profile.avatar || undefined"
          class="profile-card__avatar"
        >
          {{ avatarLetter }}
        </el-avatar>
        <h2 class="profile-card__name">
          {{ displayName }}
        </h2>
        <p class="profile-card__username">
          @{{ profile.username }}
        </p>
        <p class="profile-card__meta">
          注册时间：{{ formatDate(profile.createdAt) }}
        </p>
        <el-button
          class="profile-card__edit"
          @click="openEditDialog"
        >
          编辑资料
        </el-button>
      </div>

      <div class="stats-card">
        <div class="stats-card__item">
          <span class="stats-card__value">{{ stats.articleCount }}</span>
          <span class="stats-card__label">文章</span>
        </div>
        <div class="stats-card__item">
          <span class="stats-card__value">{{ formatViews(stats.totalViews) }}</span>
          <span class="stats-card__label">总浏览</span>
        </div>
      </div>
    </aside>

    <section class="profile-main">
      <header class="profile-main__header">
        <h1 class="profile-main__title">
          我的文章
        </h1>
        <el-button
          type="primary"
          @click="goWrite"
        >
          写文章
        </el-button>
      </header>

      <el-table
        v-loading="listLoading"
        :data="articles"
        class="profile-main__table"
      >
        <el-table-column
          label="标题"
          min-width="240"
        >
          <template #default="{ row }">
            <router-link
              :to="{ name: 'article-detail', params: { id: row.id } }"
              class="profile-main__link"
            >
              {{ row.title }}
            </router-link>
          </template>
        </el-table-column>
        <el-table-column
          label="分类"
          width="120"
        >
          <template #default="{ row }">
            {{ row.category || '—' }}
          </template>
        </el-table-column>
        <el-table-column
          label="状态"
          width="100"
        >
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.status)">
              {{ row.status === 'published' ? '已发布' : '草稿' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column
          label="浏览量"
          width="100"
        >
          <template #default="{ row }">
            {{ row.status === 'published' ? formatViews(row.views) : '—' }}
          </template>
        </el-table-column>
        <el-table-column
          label="创建时间"
          width="120"
        >
          <template #default="{ row }">
            {{ formatDate(row.createdAt) }}
          </template>
        </el-table-column>
        <el-table-column
          label="操作"
          width="140"
        >
          <template #default="{ row }">
            <el-button
              link
              type="primary"
              @click="goEdit(row as ArticleListItem)"
            >
              编辑
            </el-button>
            <el-button
              link
              type="danger"
              @click="askDelete(row as ArticleListItem)"
            >
              删除
            </el-button>
          </template>
        </el-table-column>
        <template #empty>
          <div class="profile-main__empty">
            <p>
              还没有文章，
              <el-button
                link
                type="primary"
                @click="goWrite"
              >
                去写一篇
              </el-button>
            </p>
          </div>
        </template>
      </el-table>

      <el-pagination
        v-if="total > PAGE_SIZE"
        class="profile-main__pagination"
        background
        layout="prev, pager, next"
        :total="total"
        :page-size="PAGE_SIZE"
        :current-page="page"
        @current-change="handlePageChange"
      />
    </section>

    <ConfirmDialog
      v-model="deleteVisible"
      title="删除文章"
      :content="`确定删除文章《${deleteTarget?.title ?? ''}》吗？删除后不可恢复。`"
      confirm-text="删除"
      :loading="deleting"
      @confirm="confirmDelete"
    />

    <el-dialog
      v-model="editVisible"
      title="编辑资料"
      width="480px"
      :close-on-click-modal="false"
    >
      <el-form
        ref="editFormRef"
        :model="editForm"
        :rules="editRules"
        label-position="top"
      >
        <el-form-item label="昵称">
          <el-input
            v-model="editForm.nickname"
            placeholder="选填，最长 20 字，留空则展示用户名"
            maxlength="20"
            clearable
          />
        </el-form-item>
        <el-form-item
          label="邮箱"
          :error="emailServerError || undefined"
        >
          <el-input
            v-model="editForm.email"
            placeholder="请输入邮箱"
            clearable
            @input="emailServerError = ''"
          />
        </el-form-item>
        <el-form-item label="头像地址">
          <el-input
            v-model="editForm.avatar"
            placeholder="http(s):// 或 /uploads/ 开头，选填"
            clearable
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editVisible = false">
          取消
        </el-button>
        <el-button
          type="primary"
          :loading="saving"
          @click="saveProfile"
        >
          保存
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.profile-page {
  display: grid;
  grid-template-columns: 280px 1fr;
  gap: var(--space-5);
  padding: var(--space-5) 0 var(--space-6);
  align-items: start;
}

.profile-sidebar {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
}

.profile-card,
.stats-card {
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-card);
}

.profile-card {
  padding: var(--space-5);
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
}

.profile-card__avatar {
  margin-bottom: var(--space-3);
  background: var(--color-primary);
  font-size: 32px;
  font-weight: 700;
}

.profile-card__name {
  margin: 0 0 var(--space-1);
  font-size: 18px;
  font-weight: 700;
  color: var(--color-text);
}

.profile-card__username {
  margin: 0 0 var(--space-3);
  font-size: 13px;
  color: var(--color-text-secondary);
}

.profile-card__meta {
  margin: 0 0 var(--space-4);
  font-size: 13px;
  color: var(--color-text-secondary);
}

.profile-card__edit {
  width: 100%;
}

.stats-card {
  padding: var(--space-4) 0;
  display: flex;
}

.stats-card__item {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--space-1);
}

.stats-card__item + .stats-card__item {
  border-left: 1px solid var(--color-border);
}

.stats-card__value {
  font-size: 22px;
  font-weight: 700;
  color: var(--color-text);
}

.stats-card__label {
  font-size: 13px;
  color: var(--color-text-secondary);
}

.profile-main {
  min-width: 0;
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-card);
  padding: var(--space-5);
}

.profile-main__header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: var(--space-4);
}

.profile-main__title {
  margin: 0;
  font-size: 20px;
  font-weight: 700;
  color: var(--color-text);
}

.profile-main__link {
  color: var(--color-primary);
  text-decoration: none;
}

.profile-main__link:hover {
  color: var(--color-primary-hover);
}

.profile-main__empty {
  padding: var(--space-5) 0;
  color: var(--color-text-secondary);
}

.profile-main__empty p {
  margin: 0;
}

.profile-main__pagination {
  margin-top: var(--space-4);
  justify-content: center;
}
</style>
