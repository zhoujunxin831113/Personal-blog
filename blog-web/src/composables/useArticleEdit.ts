import { computed, onBeforeUnmount, reactive, ref, watch } from 'vue'
import { onBeforeRouteLeave, useRoute, useRouter } from 'vue-router'
import dayjs from 'dayjs'
import {
  createArticle,
  getArticle,
  listCategories,
  updateArticle
} from '@/api/article'
import type { ArticleSavePayload, ArticleStatus } from '@/types'
import { useUserStore } from '@/stores/user'

const TITLE_MAX = 100
const CATEGORY_MAX = 50
const CONTENT_MIN = 10
const AUTOSAVE_INTERVAL = 5000

export interface DraftShape {
  title: string
  content: string
  category: string
  tags: string[]
  cover: string
}

function createEmptyDraft(): DraftShape {
  return { title: '', content: '', category: '', tags: [], cover: '' }
}

/**
 * 写文章 / 编辑文章共用逻辑：服务端数据加载、本地草稿节流保存与恢复、
 * 发布前校验、路由离开确认。视图只负责渲染与事件绑定。
 */
export function useArticleEdit() {
  const route = useRoute()
  const router = useRouter()
  const userStore = useUserStore()

  const isEdit = computed(() => route.name === 'article-edit')
  const articleId = computed(() => Number(route.params.id))
  const draftKey = computed(() =>
    isEdit.value ? `blog.draft.${articleId.value}` : 'blog.draft.new'
  )

  const loading = ref(true)
  const loadError = ref(false)
  const submitting = ref(false)
  const formError = ref('')
  const savedAt = ref('')
  const categories = ref<string[]>([])
  const form = reactive<DraftShape>(createEmptyDraft())

  let saved = false
  let autosaveTimer: ReturnType<typeof setTimeout> | null = null

  function readLocalDraft(): DraftShape | null {
    try {
      const raw = localStorage.getItem(draftKey.value)
      if (!raw) {
        return null
      }
      const parsed = JSON.parse(raw) as Partial<DraftShape>
      return {
        title: parsed.title ?? '',
        content: parsed.content ?? '',
        category: parsed.category ?? '',
        tags: Array.isArray(parsed.tags) ? parsed.tags : [],
        cover: parsed.cover ?? ''
      }
    } catch {
      return null
    }
  }

  function writeLocalDraft(): void {
    if (!form.title.trim() && !form.content.trim()) {
      return
    }
    try {
      localStorage.setItem(draftKey.value, JSON.stringify(form))
      savedAt.value = dayjs().format('HH:mm')
    } catch {
      // 存储不可用时静默降级，不影响编辑
    }
  }

  function clearLocalDraft(): void {
    try {
      localStorage.removeItem(draftKey.value)
    } catch {
      // 忽略
    }
  }

  function applyDraft(draft: DraftShape): void {
    form.title = draft.title
    form.content = draft.content
    form.category = draft.category
    form.tags = draft.tags
    form.cover = draft.cover
  }

  function hasDraftContent(draft: DraftShape): boolean {
    return !!(draft.title.trim() || draft.content.trim())
  }

  async function promptRestore(draft: DraftShape): Promise<void> {
    try {
      await ElMessageBox.confirm('检测到未保存的草稿，是否恢复？', '草稿恢复', {
        confirmButtonText: '恢复草稿',
        cancelButtonText: '不恢复',
        type: 'warning'
      })
      applyDraft(draft)
    } catch {
      clearLocalDraft()
    }
  }

  async function init(): Promise<void> {
    loading.value = true
    try {
      categories.value = await listCategories()
      if (isEdit.value) {
        const article = await getArticle(articleId.value)
        if (userStore.currentUser?.id !== article.authorId) {
          ElMessage.error('无权编辑他人文章')
          router.replace({ name: 'home' })
          return
        }
        form.title = article.title
        form.content = article.content
        form.category = article.category ?? ''
        form.tags = article.tags ?? []
        form.cover = article.cover ?? ''
      }
      const localDraft = readLocalDraft()
      if (localDraft && hasDraftContent(localDraft)) {
        await promptRestore(localDraft)
      }
    } catch {
      loadError.value = true
    } finally {
      loading.value = false
    }
  }

  // 内容变化时节流写本地草稿，不发请求
  watch(
    () => [form.title, form.content, form.category, form.tags, form.cover],
    () => {
      if (loading.value) {
        return
      }
      if (autosaveTimer) {
        clearTimeout(autosaveTimer)
      }
      autosaveTimer = setTimeout(writeLocalDraft, AUTOSAVE_INTERVAL)
    },
    { deep: true }
  )

  function validateForPublish(): boolean {
    if (!form.title.trim()) {
      formError.value = '标题不能为空'
      return false
    }
    if (form.content.trim().length < CONTENT_MIN) {
      formError.value = '正文至少 10 个字符'
      return false
    }
    formError.value = ''
    return true
  }

  function buildPayload(status: ArticleStatus): ArticleSavePayload {
    return {
      title: form.title.trim(),
      content: form.content,
      cover: form.cover || null,
      category: form.category.trim() || null,
      tags: form.tags,
      status
    }
  }

  async function handleSubmit(status: ArticleStatus): Promise<void> {
    if (status === 'published' && !validateForPublish()) {
      return
    }
    if (!form.title.trim() || form.content.trim().length < CONTENT_MIN) {
      ElMessage.warning('标题不能为空且正文至少 10 个字符')
      return
    }
    submitting.value = true
    try {
      const payload = buildPayload(status)
      let id = articleId.value
      if (isEdit.value) {
        await updateArticle(articleId.value, payload)
      } else {
        id = (await createArticle(payload)).id
      }
      saved = true
      clearLocalDraft()
      ElMessage.success(status === 'published' ? '文章已发布' : '草稿已保存')
      router.replace({ name: 'article-detail', params: { id } })
    } catch {
      // 拦截器已提示错误，停留在编辑页保留内容
    } finally {
      submitting.value = false
    }
  }

  function handleCategoryChange(value: string): void {
    form.category = value.slice(0, CATEGORY_MAX)
  }

  onBeforeRouteLeave(async () => {
    if (saved || !hasDraftContent(form)) {
      return true
    }
    try {
      await ElMessageBox.confirm('当前内容尚未保存，确定离开吗？', '离开确认', {
        confirmButtonText: '离开',
        cancelButtonText: '继续编辑',
        type: 'warning'
      })
      return true
    } catch {
      return false
    }
  })

  onBeforeUnmount(() => {
    if (autosaveTimer) {
      clearTimeout(autosaveTimer)
    }
  })

  void init()

  return {
    TITLE_MAX,
    isEdit,
    loading,
    loadError,
    submitting,
    formError,
    savedAt,
    categories,
    form,
    handleSubmit,
    handleCategoryChange,
    clearFormError: () => {
      formError.value = ''
    }
  }
}
