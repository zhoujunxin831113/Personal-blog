<script setup lang="ts">
withDefaults(
  defineProps<{
    rows?: number
  }>(),
  {
    rows: 3
  }
)
</script>

<template>
  <div
    class="loading-skeleton"
    aria-label="加载中"
  >
    <el-skeleton-item
      v-for="n in rows"
      :key="n"
      variant="rect"
      class="loading-skeleton__item"
    />
  </div>
</template>

<style scoped>
.loading-skeleton {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
}

.loading-skeleton__item {
  width: 100%;
  height: 120px;
  border-radius: var(--radius-md);
}
</style>
