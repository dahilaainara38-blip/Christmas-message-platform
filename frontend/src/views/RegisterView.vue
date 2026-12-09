<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import AppShell from '../components/AppShell.vue'
import { ApiError } from '../lib/api'
import { useAuth } from '../stores/auth'

const auth = useAuth()
const router = useRouter()

const nickname = ref('')
const email = ref('')
const password = ref('')
const confirmPassword = ref('')
const loading = ref(false)
const error = ref('')

async function submit() {
  error.value = ''
  if (password.value !== confirmPassword.value) {
    error.value = '两次输入的密码不一致。'
    return
  }

  loading.value = true
  try {
    await auth.register(email.value, password.value, nickname.value)
    await router.push('/login?registered=1')
  } catch (reason) {
    error.value =
      reason instanceof ApiError ? reason.message : '账户没有创建成功，请稍后再试。'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <AppShell>
    <main class="auth-page section-shell">
      <section class="auth-intro">
        <h1>先种下一棵树。</h1>
        <p>账户只用于管理属于你的留言墙。来留言的朋友不需要注册。</p>
      </section>

      <section class="form-panel" aria-labelledby="register-title">
        <h2 id="register-title">创建账户</h2>
        <form novalidate @submit.prevent="submit">
          <div class="field">
            <label for="register-nickname">你的称呼</label>
            <input
              id="register-nickname"
              v-model="nickname"
              name="nickname"
              type="text"
              autocomplete="nickname"
              maxlength="40"
              required
            />
          </div>
          <div class="field">
            <label for="register-email">邮箱</label>
            <input
              id="register-email"
              v-model="email"
              name="email"
              type="email"
              autocomplete="email"
              inputmode="email"
              required
            />
          </div>
          <div class="field">
            <label for="register-password">密码</label>
            <input
              id="register-password"
              v-model="password"
              name="password"
              type="password"
              autocomplete="new-password"
              minlength="10"
              required
              aria-describedby="password-help"
            />
            <p id="password-help" class="field-help">至少 10 位，同时包含字母和数字。</p>
          </div>
          <div class="field">
            <label for="register-confirm">再输入一次密码</label>
            <input
              id="register-confirm"
              v-model="confirmPassword"
              name="confirmPassword"
              type="password"
              autocomplete="new-password"
              minlength="10"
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
            {{ loading ? '创建中' : '创建账户' }}
          </button>
        </form>

        <p class="form-switch">
          已经有账户？
          <RouterLink to="/login">去登录</RouterLink>
        </p>
      </section>
    </main>
  </AppShell>
</template>
