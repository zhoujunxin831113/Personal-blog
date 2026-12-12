<script setup lang="ts">
defineProps<{
  page: number
  total: number
  size: number
}>()

const emit = defineEmits<{
  (e: 'update:page', value: number): void
  (e: 'change', value: number): void
}>()

function handleChange(value: number): void {
  emit('update:page', value)
  emit('change', value)
}
</script>

<template>
  <div
    v-if="total > size"
    class="pagination"
  >
    <el-pagination
      :current-page="page"
      :page-size="size"
      :total="total"
      layout="prev, pager, next"
      background
      @current-change="handleChange"
    />
  </div>
</template>

<style scoped>
.pagination {
  display: flex;
  justify-content: center;
  padding: var(--space-5) 0;
}
</style>
