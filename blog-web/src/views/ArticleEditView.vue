<script setup lang="ts">
import { useRouter } from 'vue-router'
import MarkdownEditor from '@/components/editor/MarkdownEditor.vue'
import TagInput from '@/components/editor/TagInput.vue'
import CoverUploader from '@/components/editor/CoverUploader.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import { useArticleEdit } from '@/composables/useArticleEdit'

const router = useRouter()
const {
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
  clearFormError
} = useArticleEdit()
</script>

<template>
  <div class="editor-page">
    <EmptyState
      v-if="loadError"
      text="文章不存在或加载失败"
      action-text="返回首页"
      @action="router.push({ name: 'home' })"
    />

    <template v-else>
      <el-skeleton
        v-if="loading"
        :rows="8"
        animated
      />

      <form
        v-else
        class="editor-form"
        @submit.prevent
      >
        <header class="editor-form__header">
          <h1 class="editor-form__title">
            {{ isEdit ? '编辑文章' : '写文章' }}
          </h1>
          <div class="editor-form__actions">
            <span
              v-if="formError"
              class="editor-form__error"
              role="alert"
            >
              {{ formError }}
            </span>
            <el-button
              class="editor-form__button"
              :loading="submitting"
              @click="handleSubmit('draft')"
            >
              存草稿
            </el-button>
            <el-button
              class="editor-form__button"
              type="primary"
              :loading="submitting"
              @click="handleSubmit('published')"
            >
              发布
            </el-button>
          </div>
        </header>

        <el-input
          v-model="form.title"
          class="editor-form__title-input"
          :maxlength="TITLE_MAX"
          show-word-limit
          placeholder="请输入标题（必填，最多 100 字）"
          aria-label="文章标题"
          @input="clearFormError"
        />

        <div class="editor-form__row">
          <div class="editor-form__field">
            <label
              class="editor-form__label"
              for="article-category"
            >
              分类
            </label>
            <el-select
              id="article-category"
              v-model="form.category"
              class="editor-form__category"
              filterable
              allow-create
              default-first-option
              clearable
              placeholder="选择或输入新分类（最多 50 字）"
              @change="handleCategoryChange(form.category)"
            >
              <el-option
                v-for="item in categories"
                :key="item"
                :label="item"
                :value="item"
              />
            </el-select>
          </div>
          <div class="editor-form__field">
            <label class="editor-form__label">
              标签
            </label>
            <TagInput v-model="form.tags" />
          </div>
        </div>

        <div class="editor-form__field">
          <label class="editor-form__label">
            封面
          </label>
          <CoverUploader v-model="form.cover" />
        </div>

        <div class="editor-form__field">
          <label class="editor-form__label">
            正文
          </label>
          <MarkdownEditor v-model="form.content" />
        </div>

        <p
          v-if="savedAt"
          class="editor-form__autosave"
        >
          已自动保存 {{ savedAt }}（本地草稿）
        </p>
      </form>
    </template>
  </div>
</template>

<style scoped>
.editor-page {
  padding: var(--space-4) 0 var(--space-6);
}

.editor-form__header {
  position: sticky;
  top: 0;
  z-index: 5;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  padding: var(--space-3) 0;
  background: var(--color-bg);
}

.editor-form__title {
  margin: 0;
  font-size: 24px;
  font-weight: 700;
  color: var(--color-text);
}

.editor-form__actions {
  display: flex;
  align-items: center;
  gap: var(--space-2);
}

.editor-form__button {
  min-height: 44px;
}

.editor-form__error {
  font-size: 13px;
  color: var(--color-danger);
}

.editor-form__title-input {
  margin-bottom: var(--space-4);
}

.editor-form__title-input :deep(.el-input__wrapper) {
  padding: var(--space-2) var(--space-3);
}

.editor-form__row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: var(--space-4);
  margin-bottom: var(--space-4);
}

.editor-form__field {
  margin-bottom: var(--space-4);
}

.editor-form__label {
  display: block;
  margin-bottom: var(--space-2);
  font-size: 14px;
  font-weight: 600;
  color: var(--color-text);
}

.editor-form__category {
  width: 100%;
}

.editor-form__autosave {
  margin: 0;
  font-size: 13px;
  color: var(--color-text-secondary);
}

@media (max-width: 767px) {
  .editor-form__header {
    flex-direction: column;
    align-items: stretch;
  }

  .editor-form__actions {
    justify-content: flex-end;
  }

  .editor-form__row {
    grid-template-columns: 1fr;
    gap: 0;
  }
}
</style>
