<script setup lang="ts">
import { onBeforeUnmount, ref, watch } from 'vue'
import { CircleClose, Search } from '@element-plus/icons-vue'

const props = defineProps<{
  modelValue: string
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: string): void
  (e: 'search', value: string): void
  (e: 'submit', value: string): void
  (e: 'clear'): void
}>()

// 输入框本地值，与外部 modelValue 保持同步
const keyword = ref(props.modelValue)
let debounceTimer: ReturnType<typeof setTimeout> | null = null

watch(
  () => props.modelValue,
  (value) => {
    if (value !== keyword.value) {
      keyword.value = value
    }
  }
)

// 输入防抖 300ms 后触发搜索
function handleInput(value: string): void {
  keyword.value = value
  emit('update:modelValue', value)
  if (debounceTimer) {
    clearTimeout(debounceTimer)
  }
  debounceTimer = setTimeout(() => {
    emit('search', value.trim())
  }, 300)
}

// 回车立即搜索（取消防抖等待），作为明确动作进入历史栈
function handleEnter(): void {
  if (debounceTimer) {
    clearTimeout(debounceTimer)
  }
  emit('submit', keyword.value.trim())
}

function handleClear(): void {
  if (debounceTimer) {
    clearTimeout(debounceTimer)
  }
  keyword.value = ''
  emit('update:modelValue', '')
  emit('clear')
}

onBeforeUnmount(() => {
  if (debounceTimer) {
    clearTimeout(debounceTimer)
  }
})
</script>

<template>
  <div class="search-box">
    <el-icon class="search-box__icon">
      <Search />
    </el-icon>
    <input
      v-model="keyword"
      type="text"
      class="search-box__input"
      placeholder="搜索文章标题或内容…"
      aria-label="搜索文章"
      @input="handleInput(keyword)"
      @keyup.enter="handleEnter"
    >
    <el-icon
      v-if="keyword"
      class="search-box__clear"
      role="button"
      aria-label="清空搜索"
      @click="handleClear"
    >
      <CircleClose />
    </el-icon>
  </div>
</template>

<style scoped>
.search-box {
  position: relative;
  display: flex;
  align-items: center;
}

.search-box__icon {
  position: absolute;
  left: var(--space-3);
  color: var(--color-text-secondary);
  pointer-events: none;
}

.search-box__input {
  width: 100%;
  height: 44px;
  padding: 0 var(--space-5) 0 40px;
  font-size: 15px;
  color: var(--color-text);
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  outline: none;
  transition: border-color 160ms ease;
}

.search-box__input:focus {
  border-color: var(--color-primary);
}

.search-box__clear {
  position: absolute;
  right: var(--space-3);
  color: var(--color-text-secondary);
  cursor: pointer;
}
</style>
