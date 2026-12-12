<script setup lang="ts">
defineProps<{
  modelValue: boolean
  title?: string
  content?: string
  confirmText?: string
  loading?: boolean
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: boolean): void
  (e: 'confirm'): void
  (e: 'cancel'): void
}>()

function close(): void {
  emit('update:modelValue', false)
}

function handleConfirm(): void {
  emit('confirm')
}

function handleCancel(): void {
  emit('cancel')
  close()
}
</script>

<template>
  <el-dialog
    :model-value="modelValue"
    :title="title || '提示'"
    width="420px"
    :close-on-click-modal="false"
    @update:model-value="emit('update:modelValue', $event)"
    @close="handleCancel"
  >
    <p class="confirm-dialog__content">
      {{ content || '确定执行该操作吗？' }}
    </p>
    <template #footer>
      <el-button @click="handleCancel">
        取消
      </el-button>
      <el-button
        type="danger"
        :loading="loading"
        @click="handleConfirm"
      >
        {{ confirmText || '确定' }}
      </el-button>
    </template>
  </el-dialog>
</template>

<style scoped>
.confirm-dialog__content {
  margin: 0;
  font-size: 14px;
  color: var(--color-text);
  line-height: 1.6;
}
</style>
