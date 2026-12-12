<script setup lang="ts">
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Menu } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()
const route = useRoute()
const router = useRouter()

const isLogin = computed(() => userStore.isLogin)
const displayName = computed(() => userStore.displayName)

const drawerVisible = ref(false)

const activeMenu = computed(() => {
  if (route.path === '/') {
    return '/'
  }
  if (route.path.startsWith('/profile')) {
    return '/profile'
  }
  if (route.path.startsWith('/write')) {
    return '/write'
  }
  return ''
})

function closeDrawer(): void {
  drawerVisible.value = false
}

function go(routeLocation: { name: string }): void {
  closeDrawer()
  router.push(routeLocation)
}

async function handleLogout(): Promise<void> {
  try {
    await ElMessageBox.confirm('确定退出登录吗？', '提示', {
      confirmButtonText: '退出',
      cancelButtonText: '取消',
      type: 'warning'
    })
    userStore.logout()
    closeDrawer()
    router.push({ name: 'home' })
  } catch {
    // 用户取消，不做处理
  }
}
</script>

<template>
  <header class="app-header">
    <div class="app-header__inner">
      <router-link
        to="/"
        class="app-header__logo"
      >
        个人博客
      </router-link>

      <el-menu
        mode="horizontal"
        :default-active="activeMenu"
        :ellipsis="false"
        router
        class="app-header__menu"
      >
        <el-menu-item index="/">
          首页
        </el-menu-item>
        <el-menu-item
          v-if="isLogin"
          index="/write"
        >
          写文章
        </el-menu-item>
      </el-menu>

      <div class="app-header__actions">
        <template v-if="isLogin">
          <el-button
            type="primary"
            plain
            class="app-header__write-btn"
            @click="router.push({ name: 'article-create' })"
          >
            写文章
          </el-button>
          <el-dropdown trigger="click">
            <span class="app-header__user">
              <el-avatar
                :size="32"
                :src="userStore.currentUser?.avatar || undefined"
              >
                {{ displayName.charAt(0).toUpperCase() }}
              </el-avatar>
              <span class="app-header__name">{{ displayName }}</span>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item @click="router.push({ name: 'profile' })">
                  个人中心
                </el-dropdown-item>
                <el-dropdown-item
                  divided
                  @click="handleLogout"
                >
                  退出登录
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </template>
        <template v-else>
          <el-button @click="router.push({ name: 'login' })">
            登录
          </el-button>
          <el-button
            type="primary"
            @click="router.push({ name: 'register' })"
          >
            注册
          </el-button>
        </template>

        <el-button
          class="app-header__hamburger"
          text
          aria-label="打开菜单"
          @click="drawerVisible = true"
        >
          <el-icon :size="22">
            <Menu />
          </el-icon>
        </el-button>
      </div>
    </div>

    <!-- 移动端抽屉菜单：<768px 显示 -->
    <el-drawer
      v-model="drawerVisible"
      title="菜单"
      direction="rtl"
      size="240px"
    >
      <nav class="app-drawer">
        <router-link
          to="/"
          class="app-drawer__item"
          @click="closeDrawer"
        >
          首页
        </router-link>
        <template v-if="isLogin">
          <a
            class="app-drawer__item"
            @click="go({ name: 'article-create' })"
          >写文章</a>
          <a
            class="app-drawer__item"
            @click="go({ name: 'profile' })"
          >个人中心</a>
          <a
            class="app-drawer__item app-drawer__item--danger"
            @click="handleLogout"
          >
            退出登录
          </a>
        </template>
        <template v-else>
          <a
            class="app-drawer__item"
            @click="go({ name: 'login' })"
          >登录</a>
          <a
            class="app-drawer__item"
            @click="go({ name: 'register' })"
          >注册</a>
        </template>
      </nav>
    </el-drawer>
  </header>
</template>

<style scoped>
.app-header {
  position: sticky;
  top: 0;
  z-index: 100;
  background: var(--color-surface);
  border-bottom: 1px solid var(--color-border);
}

.app-header__inner {
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 var(--space-4);
  height: 64px;
  display: flex;
  align-items: center;
  gap: var(--space-5);
}

.app-header__logo {
  font-size: 20px;
  font-weight: 700;
  color: var(--color-primary);
  text-decoration: none;
  white-space: nowrap;
}

.app-header__menu {
  flex: 1;
  border-bottom: none;
}

.app-header__actions {
  display: flex;
  align-items: center;
  gap: var(--space-2);
}

.app-header__user {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  cursor: pointer;
  outline: none;
}

.app-header__name {
  font-size: 14px;
  color: var(--color-text);
}

.app-header__hamburger {
  display: none;
}

.app-drawer__item {
  display: block;
  padding: var(--space-3) var(--space-4);
  font-size: 15px;
  color: var(--color-text);
  text-decoration: none;
  cursor: pointer;
  border-radius: var(--radius-sm);
}

.app-drawer__item:hover {
  background: var(--color-primary-light);
}

.app-drawer__item--danger {
  color: var(--color-danger);
}

@media (max-width: 767px) {
  .app-header__menu,
  .app-header__name,
  .app-header__write-btn {
    display: none;
  }

  .app-header__hamburger {
    display: inline-flex;
  }
}
</style>
