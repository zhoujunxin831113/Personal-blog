<script setup lang="ts">
import { ref } from 'vue'
import { Close } from '@element-plus/icons-vue'

const MAX_TAGS = 5

const props = defineProps<{
  modelValue: string[]
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: string[]): void
}>()

const inputText = ref('')
// 中文输入法组词中按回车只确认候选词，不触发添加
const composing = ref(false)

function addTag(): void {
  if (composing.value) {
    return
  }
  const tag = inputText.value.trim()
  if (!tag) {
    return
  }
  if (props.modelValue.length >= MAX_TAGS) {
    ElMessage.warning('最多 5 个标签')
    return
  }
  if (props.modelValue.includes(tag)) {
    ElMessage.warning('标签已存在')
    inputText.value = ''
    return
  }
  emit('update:modelValue', [...props.modelValue, tag])
  inputText.value = ''
}

function removeTag(index: number): void {
  emit(
    'update:modelValue',
    props.modelValue.filter((_, i) => i !== index)
  )
}
</script>

<template>
  <div class="tag-input">
    <ul class="tag-input__list">
      <li
        v-for="(tag, index) in modelValue"
        :key="tag"
        class="tag-input__tag"
      >
        <span class="tag-input__label">{{ tag }}</span>
        <el-icon
          class="tag-input__close"
          role="button"
          :aria-label="`移除标签 ${tag}`"
          @click="removeTag(index)"
        >
          <Close />
        </el-icon>
      </li>
    </ul>
    <input
      v-model="inputText"
      type="text"
      class="tag-input__field"
      :placeholder="modelValue.length >= MAX_TAGS ? '已达上限 5 个' : '输入后回车添加标签'"
      :disabled="modelValue.length >= MAX_TAGS"
      aria-label="文章标签"
      @compositionstart="composing = true"
      @compositionend="composing = false"
      @keydown.enter.prevent="addTag"
    >
  </div>
</template>

<style scoped>
.tag-input {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-2);
  min-height: 44px;
  padding: var(--space-1) var(--space-3);
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  transition: border-color 160ms ease;
}

.tag-input:focus-within {
  border-color: var(--color-primary);
}

.tag-input__list {
  display: contents;
}

.tag-input__tag {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  padding: 2px 6px 2px 10px;
  font-size: 13px;
  color: var(--color-primary);
  background: var(--color-primary-light);
  border-radius: var(--radius-sm);
  list-style: none;
}

.tag-input__close {
  padding: 2px;
  border-radius: 50%;
  cursor: pointer;
}

.tag-input__close:hover {
  color: var(--color-primary-hover);
}

.tag-input__field {
  flex: 1;
  min-width: 0;
  height: 36px;
  font-size: 14px;
  color: var(--color-text);
  background: transparent;
  border: none;
  outline: none;
}

.tag-input__field:disabled {
  cursor: not-allowed;
}
</style>
