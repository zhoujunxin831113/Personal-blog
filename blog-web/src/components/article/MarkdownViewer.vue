<script setup lang="ts">
import { computed } from 'vue'
import { renderMarkdown } from '@/utils/markdown'

const props = defineProps<{
  content: string
}>()

// 唯一渲染入口：markdown-it -> DOMPurify，净化后才允许 v-html
const html = computed(() => renderMarkdown(props.content))
</script>

<template>
  <div
    class="markdown-body"
    v-html="html"
  />
</template>
