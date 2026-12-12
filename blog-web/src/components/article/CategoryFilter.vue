<script setup lang="ts">
defineProps<{
  categories: string[]
  modelValue: string
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: string): void
  (e: 'change', value: string): void
}>()

function select(category: string): void {
  emit('update:modelValue', category)
  emit('change', category)
}
</script>

<template>
  <nav
    class="category-filter"
    aria-label="文章分类筛选"
  >
    <button
      type="button"
      class="category-filter__item"
      :class="{ 'is-active': modelValue === '' }"
      @click="select('')"
    >
      全部
    </button>
    <button
      v-for="category in categories"
      :key="category"
      type="button"
      class="category-filter__item"
      :class="{ 'is-active': modelValue === category }"
      @click="select(category)"
    >
      {{ category }}
    </button>
  </nav>
</template>

<style scoped>
.category-filter {
  display: flex;
  gap: var(--space-4);
  overflow-x: auto;
  padding-bottom: var(--space-1);
  scrollbar-width: none;
}

.category-filter::-webkit-scrollbar {
  display: none;
}

.category-filter__item {
  position: relative;
  flex: 0 0 auto;
  min-height: 44px;
  padding: var(--space-2) var(--space-1);
  font-size: 15px;
  color: var(--color-text-secondary);
  background: none;
  border: none;
  cursor: pointer;
  white-space: nowrap;
}

/* 选中项主色下划线 */
.category-filter__item.is-active {
  color: var(--color-primary);
  font-weight: 700;
}

.category-filter__item.is-active::after {
  content: '';
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
  height: 2px;
  background: var(--color-primary);
  border-radius: 1px;
}
</style>
