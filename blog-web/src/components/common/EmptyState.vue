<script setup lang="ts">
defineProps<{
  text?: string
  actionText?: string
}>()

const emit = defineEmits<{
  (e: 'action'): void
}>()
</script>

<template>
  <div class="empty-state">
    <el-empty :description="text || '暂无数据'">
      <el-button
        v-if="actionText"
        type="primary"
        @click="emit('action')"
      >
        {{ actionText }}
      </el-button>
    </el-empty>
  </div>
</template>

<style scoped>
.empty-state {
  padding: var(--space-6) 0;
}
</style>
