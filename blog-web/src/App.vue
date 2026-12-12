<script setup lang="ts">
import { onMounted } from 'vue'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import AppHeader from '@/components/layout/AppHeader.vue'
import AppFooter from '@/components/layout/AppFooter.vue'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()

// 刷新后若本地有 token，恢复当前用户信息；失败由响应拦截器统一处理
onMounted(() => {
  if (userStore.isLogin && !userStore.currentUser) {
    userStore.fetchMe()
  }
})
</script>

<template>
  <el-config-provider :locale="zhCn">
    <div class="app-layout">
      <AppHeader />
      <main class="app-main">
        <router-view />
      </main>
      <AppFooter />
    </div>
  </el-config-provider>
</template>

<style scoped>
.app-layout {
  display: flex;
  flex-direction: column;
  min-height: 100vh;
}

.app-main {
  flex: 1;
  width: 100%;
  max-width: 1200px;
  margin: 0 auto;
  padding: var(--space-5) var(--space-4);
  box-sizing: border-box;
}
</style>
