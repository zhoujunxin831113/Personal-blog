<script setup lang="ts">
import { ref } from 'vue'
import { Plus } from '@element-plus/icons-vue'
import { uploadImage } from '@/api/article'

const MAX_SIZE = 2 * 1024 * 1024
const ALLOWED_TYPES = ['image/jpeg', 'image/png', 'image/webp']

defineProps<{
  modelValue: string
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: string): void
}>()

const uploading = ref(false)
const fileInput = ref<HTMLInputElement | null>(null)

function pickFile(): void {
  fileInput.value?.click()
}

async function handleChange(event: Event): Promise<void> {
  const target = event.target as HTMLInputElement
  const file = target.files?.[0]
  // 同一文件可重复选择：先清空 value，保证再次选择仍触发 change
  target.value = ''
  if (!file) {
    return
  }
  if (!ALLOWED_TYPES.includes(file.type)) {
    ElMessage.error('只支持 jpg/png/webp 格式')
    return
  }
  if (file.size > MAX_SIZE) {
    ElMessage.error('图片大小不能超过 2MB')
    return
  }
  uploading.value = true
  try {
    const result = await uploadImage(file)
    emit('update:modelValue', result.url)
  } catch {
    // 拦截器已弹错误提示；上传失败不动 modelValue，保留原有封面
  } finally {
    uploading.value = false
  }
}

function removeCover(): void {
  emit('update:modelValue', '')
}
</script>

<template>
  <div class="cover-uploader">
    <input
      ref="fileInput"
      type="file"
      accept="image/jpeg,image/png,image/webp"
      class="cover-uploader__input"
      @change="handleChange"
    >

    <div
      v-if="modelValue"
      class="cover-uploader__preview"
    >
      <img
        :src="modelValue"
        alt="文章封面预览"
        class="cover-uploader__image"
      >
      <div class="cover-uploader__mask">
        <el-button
          size="small"
          :loading="uploading"
          @click="pickFile"
        >
          重新上传
        </el-button>
        <el-button
          size="small"
          type="danger"
          plain
          :disabled="uploading"
          @click="removeCover"
        >
          移除
        </el-button>
      </div>
    </div>

    <button
      v-else
      type="button"
      class="cover-uploader__trigger"
      :disabled="uploading"
      @click="pickFile"
    >
      <el-icon
        v-loading="uploading"
        :size="22"
      >
        <Plus />
      </el-icon>
      <span class="cover-uploader__hint">{{ uploading ? '上传中…' : '点击上传封面' }}</span>
      <span class="cover-uploader__tip">jpg/png/webp，≤2MB</span>
    </button>
  </div>
</template>

<style scoped>
.cover-uploader {
  width: 100%;
  max-width: 320px;
}

.cover-uploader__input {
  display: none;
}

.cover-uploader__trigger {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: var(--space-1);
  width: 100%;
  aspect-ratio: 16 / 9;
  color: var(--color-text-secondary);
  background: var(--color-surface);
  border: 1px dashed var(--color-border);
  border-radius: var(--radius-md);
  cursor: pointer;
  transition: border-color 160ms ease, color 160ms ease;
}

.cover-uploader__trigger:hover {
  color: var(--color-primary);
  border-color: var(--color-primary);
}

.cover-uploader__hint {
  font-size: 14px;
}

.cover-uploader__tip {
  font-size: 12px;
  color: var(--color-text-secondary);
}

.cover-uploader__preview {
  position: relative;
  aspect-ratio: 16 / 9;
  overflow: hidden;
  border-radius: var(--radius-md);
}

.cover-uploader__image {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.cover-uploader__mask {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: var(--space-2);
  background: rgba(31, 35, 40, 0.45);
  opacity: 0;
  transition: opacity 160ms ease;
}

.cover-uploader__preview:hover .cover-uploader__mask {
  opacity: 1;
}
</style>
