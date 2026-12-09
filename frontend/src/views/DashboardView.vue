<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import AppShell from '../components/AppShell.vue'
import { api, isUnauthorized } from '../lib/api'
import { formatShanghaiDate } from '../lib/format'
import type { WallSummary } from '../lib/types'
import { useAuth } from '../stores/auth'

const auth = useAuth()
const router = useRouter()
const walls = ref<WallSummary[]>([])
const state = ref<'loading' | 'ready' | 'error'>('loading')
const error = ref('')

async function load() {
  state.value = 'loading'
  error.value = ''
  try {
    const user = await auth.restore()
    if (!user) {
      await router.replace('/login?redirect=/dashboard')
      return
    }
    walls.value = await api.myWalls()
    state.value = 'ready'
  } catch (reason) {
    if (isUnauthorized(reason)) {
      await router.replace('/login?redirect=/dashboard')
      return
    }
    error.value = '你的圣诞树暂时没有加载出来。'
    state.value = 'error'
  }
}

onMounted(load)
</script>

<template>
  <AppShell>
    <main class="section-shell dashboard-page">
      <header class="page-heading">
        <div>
          <h1>我的圣诞树</h1>
          <p>{{ auth.user.value ? `${auth.user.value.nickname}，这里的祝福都在等你。` : '管理你的留言墙。' }}</p>
        </div>
        <RouterLink class="button button--primary" to="/create">创建一棵树</RouterLink>
      </header>

      <div v-if="state === 'loading'" class="skeleton-stack" aria-label="正在加载留言墙">
        <div class="skeleton-row"></div>
        <div class="skeleton-row"></div>
      </div>

      <div v-else-if="state === 'error'" class="empty-state">
        <h2>树还在林子里</h2>
        <p>{{ error }}</p>
        <button class="button button--quiet" type="button" @click="load">重新加载</button>
      </div>

      <div v-else-if="walls.length === 0" class="empty-state">
        <h2>还没有属于你的树</h2>
        <p>创建第一棵，把分享链接交给重要的人。</p>
        <RouterLink class="button button--primary" to="/create">创建第一棵树</RouterLink>
      </div>

      <ol v-else class="wall-list" aria-label="我的留言墙">
        <li v-for="wall in walls" :key="wall.id" class="wall-row">
          <div class="wall-row__main">
            <h2>{{ wall.title }}</h2>
            <p>
              {{ wall.locked ? `将在 ${formatShanghaiDate(wall.unlockAt)} 解锁` : '祝福已经可以阅读' }}
            </p>
            <p class="wall-row__meta">
              {{ wall.lifecycleStatus === 'PUBLISHED' ? '已分享' : '草稿' }}
            </p>
          </div>
          <dl class="wall-row__facts">
            <div>
              <dt>收到祝福</dt>
              <dd>{{ wall.messageCount }}</dd>
            </div>
            <div>
              <dt>留言状态</dt>
              <dd>{{ wall.acceptingMessages ? '接收中' : '已关闭' }}</dd>
            </div>
          </dl>
          <RouterLink class="button button--quiet" :to="`/wall/${wall.id}`">管理这棵树</RouterLink>
        </li>
      </ol>
    </main>
  </AppShell>
</template>
