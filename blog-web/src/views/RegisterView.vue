<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import type { FormInstance, FormRules } from 'element-plus'
import { Lock, Message, User } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import {
  validateEmail,
  validatePassword,
  validateUsername
} from '@/utils/validate'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const formRef = ref<FormInstance>()
const loading = ref(false)

const form = reactive({
  username: '',
  email: '',
  password: '',
  confirmPassword: ''
})

// 后端 409 冲突文案内联到字段下方（拦截器对注册接口已关闭全局弹窗）
const serverErrors = reactive({
  username: '',
  email: ''
})

type ValidatorCallback = (error?: Error) => void

function makeValidator(validate: (value: string) => string) {
  return (_rule: unknown, value: unknown, callback: ValidatorCallback): void => {
    const message = validate(typeof value === 'string' ? value.trim() : '')
    callback(message ? new Error(message) : undefined)
  }
}

const rules: FormRules = {
  username: [
    { trigger: 'blur', validator: makeValidator(validateUsername) }
  ],
  email: [
    { trigger: 'blur', validator: makeValidator(validateEmail) }
  ],
  password: [
    { trigger: 'blur', validator: makeValidator(validatePassword) }
  ],
  confirmPassword: [
    {
      trigger: 'blur',
      validator: (_rule: unknown, value: unknown, callback: ValidatorCallback): void => {
        const confirm = typeof value === 'string' ? value : ''
        if (!confirm) {
          callback(new Error('请再次输入密码'))
        } else if (confirm !== form.password) {
          callback(new Error('两次输入的密码不一致'))
        } else {
          callback()
        }
      }
    }
  ]
}

const redirectQuery = computed(() => {
  const raw = route.query.redirect
  return typeof raw === 'string' && raw ? { redirect: raw } : {}
})

function clearServerError(field: keyof typeof serverErrors): void {
  serverErrors[field] = ''
}

/** 409 文案按字段关键词内联；非冲突类错误仍走全局提示 */
function applyServerError(message: string): void {
  const hitUsername = message.includes('用户名')
  const hitEmail = message.includes('邮箱')
  if (hitUsername) {
    serverErrors.username = message
  }
  if (hitEmail) {
    serverErrors.email = message
  }
  if (!hitUsername && !hitEmail) {
    ElMessage.error(message)
  }
}

async function handleRegister(): Promise<void> {
  if (!formRef.value) {
    return
  }
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }
  loading.value = true
  try {
    await userStore.register({
      username: form.username.trim(),
      email: form.email.trim(),
      password: form.password
    })
    ElMessage.success('注册成功')
    router.push({ name: 'home' })
  } catch (error) {
    applyServerError(error instanceof Error ? error.message : '注册失败，请稍后重试')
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
          创建账号
        </h1>
        <p class="auth-card__subtitle">
          注册后即可发布文章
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
        <el-form-item
          prop="username"
          :error="serverErrors.username || undefined"
        >
          <el-input
            v-model="form.username"
            placeholder="4-20 位字母、数字或下划线"
            :prefix-icon="User"
            clearable
            autocomplete="username"
            @input="clearServerError('username')"
          />
        </el-form-item>
        <el-form-item
          prop="email"
          :error="serverErrors.email || undefined"
        >
          <el-input
            v-model="form.email"
            placeholder="请输入邮箱"
            :prefix-icon="Message"
            clearable
            autocomplete="email"
            @input="clearServerError('email')"
          />
        </el-form-item>
        <el-form-item prop="password">
          <el-input
            v-model="form.password"
            type="password"
            placeholder="6-20 位密码"
            :prefix-icon="Lock"
            show-password
            autocomplete="new-password"
          />
        </el-form-item>
        <el-form-item prop="confirmPassword">
          <el-input
            v-model="form.confirmPassword"
            type="password"
            placeholder="请再次输入密码"
            :prefix-icon="Lock"
            show-password
            autocomplete="new-password"
            @keyup.enter="handleRegister"
          />
        </el-form-item>
        <el-form-item>
          <el-button
            type="primary"
            class="auth-card__submit"
            :loading="loading"
            @click="handleRegister"
          >
            注册
          </el-button>
        </el-form-item>
      </el-form>

      <p class="auth-card__footer">
        已有账号？
        <router-link :to="{ name: 'login', query: redirectQuery }">
          去登录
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
