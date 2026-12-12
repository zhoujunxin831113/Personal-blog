<script setup lang="ts">
import { nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import MarkdownViewer from '@/components/article/MarkdownViewer.vue'

const props = defineProps<{
  modelValue: string
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: string): void
}>()

const MOBILE_QUERY = '(max-width: 767px)'
const isMobile = ref(false)
const activeTab = ref<'edit' | 'preview'>('edit')
const textareaRef = ref<HTMLTextAreaElement | null>(null)
let mediaQuery: MediaQueryList | null = null

function syncViewport(event: MediaQueryListEvent | MediaQueryList): void {
  isMobile.value = event.matches
}

onMounted(() => {
  mediaQuery = window.matchMedia(MOBILE_QUERY)
  syncViewport(mediaQuery)
  mediaQuery.addEventListener('change', syncViewport)
})

onBeforeUnmount(() => {
  mediaQuery?.removeEventListener('change', syncViewport)
})

// Tab 插入两个空格并保持光标位置，不把焦点切走
function handleTab(event: KeyboardEvent): void {
  const textarea = event.target as HTMLTextAreaElement
  event.preventDefault()
  const start = textarea.selectionStart
  const end = textarea.selectionEnd
  const next = props.modelValue.slice(0, start) + '  ' + props.modelValue.slice(end)
  emit('update:modelValue', next)
  nextTick(() => {
    textarea.selectionStart = start + 2
    textarea.selectionEnd = start + 2
  })
}
</script>

<template>
  <div class="markdown-editor">
    <div
      v-if="isMobile"
      class="markdown-editor__tabs"
      role="tablist"
    >
      <button
        type="button"
        role="tab"
        :class="['markdown-editor__tab', { 'is-active': activeTab === 'edit' }]"
        :aria-selected="activeTab === 'edit'"
        @click="activeTab = 'edit'"
      >
        编辑
      </button>
      <button
        type="button"
        role="tab"
        :class="['markdown-editor__tab', { 'is-active': activeTab === 'preview' }]"
        :aria-selected="activeTab === 'preview'"
        @click="activeTab = 'preview'"
      >
        预览
      </button>
    </div>

    <div
      :class="['markdown-editor__panes', { 'is-mobile': isMobile }]"
    >
      <textarea
        v-show="!isMobile || activeTab === 'edit'"
        ref="textareaRef"
        :value="modelValue"
        class="markdown-editor__textarea"
        placeholder="用 Markdown 书写正文，支持代码块、引用、列表、图片链接…"
        aria-label="Markdown 正文编辑区"
        @input="emit('update:modelValue', ($event.target as HTMLTextAreaElement).value)"
        @keydown.tab="handleTab"
      />
      <div
        v-show="!isMobile || activeTab === 'preview'"
        class="markdown-editor__preview"
      >
        <MarkdownViewer
          v-if="modelValue.trim()"
          :content="modelValue"
        />
        <p
          v-else
          class="markdown-editor__empty"
        >
          预览区将实时展示渲染效果
        </p>
      </div>
    </div>
  </div>
</template>

<style scoped>
.markdown-editor {
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  overflow: hidden;
  background: var(--color-surface);
}

.markdown-editor__tabs {
  display: flex;
  border-bottom: 1px solid var(--color-border);
}

.markdown-editor__tab {
  flex: 1;
  height: 44px;
  font-size: 14px;
  color: var(--color-text-secondary);
  background: var(--color-surface);
  border: none;
  border-bottom: 2px solid transparent;
  cursor: pointer;
}

.markdown-editor__tab.is-active {
  color: var(--color-primary);
  border-bottom-color: var(--color-primary);
}

.markdown-editor__panes {
  display: grid;
  grid-template-columns: 1fr 1fr;
  min-height: 480px;
}

.markdown-editor__panes.is-mobile {
  grid-template-columns: 1fr;
}

.markdown-editor__textarea {
  width: 100%;
  height: 100%;
  min-height: 480px;
  padding: var(--space-3);
  font-family: ui-monospace, 'SFMono-Regular', Consolas, 'Courier New', monospace;
  font-size: 14px;
  line-height: 1.8;
  color: var(--color-text);
  background: var(--color-surface);
  border: none;
  border-right: 1px solid var(--color-border);
  outline: none;
  resize: vertical;
}

.markdown-editor__panes.is-mobile .markdown-editor__textarea {
  border-right: none;
}

.markdown-editor__preview {
  padding: var(--space-3);
  overflow-y: auto;
  background: var(--color-surface);
}

.markdown-editor__empty {
  color: var(--color-text-secondary);
  font-size: 14px;
}
</style>
