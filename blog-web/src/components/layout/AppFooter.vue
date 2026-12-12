<script setup lang="ts">
const year = new Date().getFullYear()
</script>

<template>
  <footer class="app-footer">
    <p>© {{ year }} 个人博客 · 基于 Spring Boot 3 + Vue 3 构建</p>
  </footer>
</template>

<style scoped>
.app-footer {
  margin-top: auto;
  padding: var(--space-6) var(--space-4);
  text-align: center;
  color: var(--color-text-secondary);
  font-size: 13px;
  border-top: 1px solid var(--color-border);
}

.app-footer p {
  margin: 0;
}
</style>
