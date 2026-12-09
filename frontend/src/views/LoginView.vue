<script setup lang="ts">
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppShell from '../components/AppShell.vue'
import CaptchaDialog from '../components/CaptchaDialog.vue'
import { ApiError } from '../lib/api'
import { useAuth } from '../stores/auth'

const auth = useAuth()
const route = useRoute()
const router = useRouter()

const email = ref('')
const password = ref('')
const loading = ref(false)
const error = ref('')
const captchaDialog = ref<InstanceType<typeof CaptchaDialog> | null>(null)
const justRegistered = computed(() => route.query.registered === '1')

function submitForm() {
  void submit()
}

async function submit(captchaToken?: string) {
  error.value = ''
  loading.value = true
  try {
    await auth.login(email.value, password.value, captchaToken)
    await router.push(typeof route.query.redirect === 'string' ? route.query.redirect : '/dashboard')
  } catch (reason) {
    if (reason instanceof ApiError && reason.code === 'CAPTCHA_REQUIRED') {
      captchaDialog.value?.open()
      error.value = ''
    } else {
      error.value =
        reason instanceof ApiError ? reason.message : '登录没有成功，请稍后再试。'
    }
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <AppShell>
    <main class="auth-page section-shell">
      <section class="auth-intro">
        <h1>回来看看树上的光。</h1>
        <p>登录后管理你的圣诞树，并在解锁后阅读朋友留下的每一句话。</p>
      </section>

      <section class="form-panel" aria-labelledby="login-title">
        <h2 id="login-title">登录</h2>
        <p v-if="justRegistered" class="notice notice--success" role="status">
          账户已经创建，请使用刚才的邮箱登录。
        </p>

        <form novalidate @submit.prevent="submitForm">
          <div class="field">
            <label for="login-email">邮箱</label>
            <input
              id="login-email"
              v-model="email"
              name="email"
              type="email"
              autocomplete="username"
              inputmode="email"
              required
            />
          </div>
          <div class="field">
            <label for="login-password">密码</label>
            <input
              id="login-password"
              v-model="password"
              name="password"
              type="password"
              autocomplete="current-password"
              required
            />
          </div>

          <p v-if="error" class="notice notice--error" role="alert">{{ error }}</p>

          <button
            class="button button--primary button--full"
            type="submit"
            :disabled="loading"
            style="white-space: nowrap"
          >
            {{ loading ? '登录中' : '登录' }}
          </button>
        </form>

        <p class="form-switch">
          还没有账户？
          <RouterLink to="/register">创建账户</RouterLink>
        </p>
      </section>
    </main>
    <CaptchaDialog ref="captchaDialog" @verified="submit" />
  </AppShell>
</template>
