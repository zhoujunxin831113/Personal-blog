<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import type { FormInstance, FormRules } from 'element-plus'
import { Lock, User } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const formRef = ref<FormInstance>()
const loading = ref(false)

const form = reactive({
  username: '',
  password: ''
})

const rules: FormRules = {
  username: [{ required: true, message: '用户名不能为空', trigger: 'blur' }],
  password: [{ required: true, message: '密码不能为空', trigger: 'blur' }]
}

// 透传 redirect 给注册页，注册成功按需求固定回首页
const redirectQuery = computed(() => {
  const raw = route.query.redirect
  return typeof raw === 'string' && raw ? { redirect: raw } : {}
})

/**
 * 解析回跳地址：decode 后只接受站内相对路径，
 * 拦截 https://evil.com、//evil.com、/\evil.com 等开放重定向载荷，非法值回首页。
 */
function resolveRedirect(raw: unknown): string {
  if (typeof raw !== 'string' || raw.length === 0) {
    return '/'
  }
  let decoded: string
  try {
    decoded = decodeURIComponent(raw)
  } catch {
    return '/'
  }
  if (!decoded.startsWith('/') || decoded.startsWith('//') || decoded.startsWith('/\\')) {
    return '/'
  }
  return decoded
}

async function handleLogin(): Promise<void> {
  if (!formRef.value) {
    return
  }
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }
  loading.value = true
  try {
    await userStore.login({
      username: form.username.trim(),
      password: form.password
    })
    router.push(resolveRedirect(route.query.redirect))
  } catch {
    // 失败文案由响应拦截器统一弹后端 message，这里只需结束 loading
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="auth-page">
    <div class="auth-card">
      <div class="auth-card__brand">
        <div class="auth-card__logo">
          博
        </div>
        <h1 class="auth-card__title">
          欢迎登录
        </h1>
        <p class="auth-card__subtitle">
          记录技术与生活
        </p>
      </div>

      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-position="top"
        size="large"
        @submit.prevent
      >
        <el-form-item prop="username">
          <el-input
            v-model="form.username"
            placeholder="请输入用户名"
            :prefix-icon="User"
            clearable
            autocomplete="username"
          />
        </el-form-item>
        <el-form-item prop="password">
          <el-input
            v-model="form.password"
            type="password"
            placeholder="请输入密码"
            :prefix-icon="Lock"
            show-password
            autocomplete="current-password"
            @keyup.enter="handleLogin"
          />
        </el-form-item>
        <el-form-item>
          <el-button
            type="primary"
            class="auth-card__submit"
            :loading="loading"
            @click="handleLogin"
          >
            登录
          </el-button>
        </el-form-item>
      </el-form>

      <p class="auth-card__footer">
        还没有账号？
        <router-link
          :to="{ name: 'register', query: redirectQuery }"
        >
          去注册
        </router-link>
      </p>
    </div>
  </div>
</template>

<style scoped>
.auth-page {
  display: flex;
  justify-content: center;
  padding: var(--space-6) 0;
}

.auth-card {
  width: 400px;
  padding: var(--space-6);
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-card);
  box-sizing: border-box;
}

.auth-card__brand {
  margin-bottom: var(--space-5);
  text-align: center;
}

.auth-card__logo {
  width: 56px;
  height: 56px;
  margin: 0 auto var(--space-3);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;
  font-weight: 700;
  color: var(--color-surface);
  background: var(--color-primary);
  border-radius: var(--radius-md);
}

.auth-card__title {
  margin: 0 0 var(--space-1);
  font-size: 22px;
  font-weight: 700;
  color: var(--color-text);
}

.auth-card__subtitle {
  margin: 0;
  font-size: 14px;
  color: var(--color-text-secondary);
}

.auth-card__submit {
  width: 100%;
}

.auth-card__footer {
  margin: 0;
  font-size: 14px;
  text-align: center;
  color: var(--color-text-secondary);
}

.auth-card__footer a {
  color: var(--color-primary);
  text-decoration: none;
}

.auth-card__footer a:hover {
  color: var(--color-primary-hover);
}
</style>
