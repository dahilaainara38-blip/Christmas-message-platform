<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuth } from '../stores/auth'

const router = useRouter()
const auth = useAuth()
const menuOpen = ref(false)

onMounted(async () => {
  try {
    await auth.restore()
  } catch {
    // Public pages remain usable when the session check is unavailable.
  }
})

async function signOut() {
  try {
    await auth.logout()
  } finally {
    menuOpen.value = false
    await router.push('/')
  }
}
</script>

<template>
  <a class="skip-link" href="#main-content">跳到主要内容</a>
  <header class="app-bar">
    <div class="app-bar__inner">
      <RouterLink class="wordmark" to="/" aria-label="Christmas Wish 首页">
        <span class="wordmark__mark" aria-hidden="true">✦</span>
        <span>Christmas Wish</span>
      </RouterLink>

      <button
        class="menu-toggle"
        type="button"
        :aria-expanded="menuOpen"
        aria-controls="primary-navigation"
        style="white-space: nowrap"
        @click="menuOpen = !menuOpen"
      >
        菜单
      </button>

      <nav
        id="primary-navigation"
        class="app-nav"
        :class="{ 'is-open': menuOpen }"
        aria-label="主导航"
      >
        <RouterLink to="/" @click="menuOpen = false">首页</RouterLink>
        <template v-if="auth.user.value">
          <RouterLink to="/dashboard" @click="menuOpen = false">我的树</RouterLink>
          <RouterLink
            v-if="auth.user.value.role === 'ADMIN'"
            to="/admin"
            @click="menuOpen = false"
          >
            内容审核
          </RouterLink>
          <RouterLink class="nav-primary" to="/create" @click="menuOpen = false">
            创建圣诞树
          </RouterLink>
          <button class="nav-action" type="button" @click="signOut">退出</button>
        </template>
        <template v-else>
          <RouterLink to="/login" @click="menuOpen = false">登录</RouterLink>
          <RouterLink class="nav-primary" to="/register" @click="menuOpen = false">
            开始创建
          </RouterLink>
        </template>
      </nav>
    </div>
  </header>

  <div id="main-content">
    <slot />
  </div>

  <footer class="site-footer">
    <div class="site-footer__inner">
      <p class="wordmark wordmark--footer">
        <span class="wordmark__mark" aria-hidden="true">✦</span>
        <span>Christmas Wish</span>
      </p>
      <p>把没来得及说的话，留给值得等待的那一天。</p>
    </div>
  </footer>
</template>
