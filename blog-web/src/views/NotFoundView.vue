<script setup lang="ts">
import { useRouter } from 'vue-router'

const router = useRouter()
</script>

<template>
  <div class="not-found">
    <h1 class="not-found__code">
      404
    </h1>
    <p class="not-found__text">
      页面不存在或已被移除
    </p>
    <el-button
      type="primary"
      @click="router.push({ name: 'home' })"
    >
      返回首页
    </el-button>
  </div>
</template>

<style scoped>
.not-found {
  padding: var(--space-6) 0;
  text-align: center;
}

.not-found__code {
  font-size: 72px;
  font-weight: 700;
  color: var(--color-primary);
  line-height: 1.2;
}

.not-found__text {
  margin-bottom: var(--space-4);
  color: var(--color-text-secondary);
}
</style>
