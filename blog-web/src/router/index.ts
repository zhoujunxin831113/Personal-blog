import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { getToken } from '@/utils/token'

const routes: RouteRecordRaw[] = [
  {
    path: '/',
    name: 'home',
    component: () => import('@/views/HomeView.vue'),
    meta: { title: '首页' }
  },
  {
    path: '/article/:id',
    name: 'article-detail',
    component: () => import('@/views/ArticleDetailView.vue'),
    meta: { title: '文章详情' }
  },
  {
    path: '/write',
    name: 'article-create',
    component: () => import('@/views/ArticleEditView.vue'),
    meta: { title: '写文章', requiresAuth: true }
  },
  {
    path: '/article/:id/edit',
    name: 'article-edit',
    component: () => import('@/views/ArticleEditView.vue'),
    meta: { title: '编辑文章', requiresAuth: true }
  },
  {
    path: '/profile',
    name: 'profile',
    component: () => import('@/views/ProfileView.vue'),
    meta: { title: '个人中心', requiresAuth: true }
  },
  {
    path: '/login',
    name: 'login',
    component: () => import('@/views/LoginView.vue'),
    meta: { title: '登录' }
  },
  {
    path: '/register',
    name: 'register',
    component: () => import('@/views/RegisterView.vue'),
    meta: { title: '注册' }
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'not-found',
    component: () => import('@/views/NotFoundView.vue'),
    meta: { title: '页面不存在' }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  // 切换路由回到顶部
  scrollBehavior() {
    return { top: 0 }
  }
})

// 全局登录守卫：无 token 访问 requiresAuth 页面时跳登录，并带回跳地址；
// 已登录访问登录/注册页直接回首页
router.beforeEach((to) => {
  if ((to.name === 'login' || to.name === 'register') && getToken()) {
    return { name: 'home' }
  }
  if (to.meta.requiresAuth && !getToken()) {
    return {
      name: 'login',
      query: to.fullPath !== '/' ? { redirect: to.fullPath } : {}
    }
  }
  return true
})

router.afterEach((to) => {
  document.title = to.meta.title ? `${to.meta.title} · 个人博客` : '个人博客'
})

export default router
