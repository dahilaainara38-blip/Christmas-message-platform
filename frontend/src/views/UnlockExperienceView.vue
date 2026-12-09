<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppShell from '../components/AppShell.vue'
import TreeScene from '../components/TreeScene.vue'
import { ApiError, api, isUnauthorized } from '../lib/api'
import { formatShanghaiDate } from '../lib/format'
import type { PrivateMessage, ThemeConfig, WallDetail } from '../lib/types'
import { useAuth } from '../stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuth()
const wall = ref<WallDetail | null>(null)
const theme = ref<ThemeConfig | null>(null)
const messages = ref<PrivateMessage[]>([])
const state = ref<'loading' | 'locked' | 'empty' | 'ready' | 'error'>('loading')
const phase = ref<'sealed' | 'opening' | 'reading' | 'complete'>('sealed')
const currentIndex = ref(0)
const error = ref('')
const deleting = ref(false)
const confirmDelete = ref(false)
const opening = ref(false)

const wallId = computed(() => String(route.params.wallId))
const current = computed(() => messages.value[currentIndex.value])
const progress = computed(() =>
  messages.value.length === 0 ? 0 : currentIndex.value + 1,
)

async function load() {
  state.value = 'loading'
  error.value = ''
  try {
    const user = await auth.restore()
    if (!user) {
      await router.replace(`/login?redirect=/wall/${wallId.value}/gift`)
      return
    }
    wall.value = await api.wall(wallId.value)
    try {
      theme.value = (await api.wallTheme(wallId.value)).config
    } catch {
      // Theme availability should never prevent the owner from reading blessings.
    }
    if (wall.value.locked) {
      state.value = 'locked'
      return
    }
    messages.value = await api.ownerMessages(wallId.value)
    if (messages.value.length === 0) {
      state.value = 'empty'
      return
    }
    state.value = 'ready'
    phase.value = messages.value.every((message) => message.openedAt)
      ? 'complete'
      : 'sealed'
  } catch (reason) {
    if (isUnauthorized(reason)) {
      await router.replace(`/login?redirect=/wall/${wallId.value}/gift`)
      return
    }
    error.value =
      reason instanceof ApiError ? reason.message : '祝福没有加载出来，请稍后再试。'
    state.value = 'error'
  }
}

async function openGift() {
  const firstUnread = messages.value.findIndex((message) => !message.openedAt)
  currentIndex.value = firstUnread >= 0 ? firstUnread : 0
  phase.value = 'opening'
  const reducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches
  await new Promise((resolve) => window.setTimeout(resolve, reducedMotion ? 120 : 900))
  phase.value = 'reading'
  await openCurrent()
}

async function openCurrent() {
  const message = current.value
  if (!message || message.openedAt) return
  opening.value = true
  error.value = ''
  try {
    const updated = await api.openMessage(wallId.value, message.id)
    messages.value[currentIndex.value] = updated
  } catch (reason) {
    error.value =
      reason instanceof ApiError ? reason.message : '这封祝福暂时没有打开。'
  } finally {
    opening.value = false
  }
}

async function previous() {
  if (currentIndex.value === 0) return
  currentIndex.value--
  confirmDelete.value = false
  await openCurrent()
}

async function next() {
  if (currentIndex.value < messages.value.length - 1) {
    currentIndex.value++
    confirmDelete.value = false
    await openCurrent()
  } else {
    phase.value = 'complete'
  }
}

async function removeCurrent() {
  const message = current.value
  if (!message) return
  deleting.value = true
  error.value = ''
  try {
    await api.deleteMessage(wallId.value, message.id)
    messages.value.splice(currentIndex.value, 1)
    confirmDelete.value = false
    if (messages.value.length === 0) {
      state.value = 'empty'
      return
    }
    if (currentIndex.value >= messages.value.length) {
      currentIndex.value = messages.value.length - 1
    }
    await openCurrent()
  } catch (reason) {
    error.value =
      reason instanceof ApiError ? reason.message : '留言没有删除成功，请稍后再试。'
  } finally {
    deleting.value = false
  }
}

onMounted(load)
</script>

<template>
  <AppShell>
    <main class="section-shell unlock-page">
      <div v-if="state === 'loading'" class="skeleton-stack">
        <div class="skeleton-row skeleton-row--tall"></div>
      </div>

      <div v-else-if="state === 'error'" class="empty-state">
        <h1>礼物暂时没有打开</h1>
        <p>{{ error }}</p>
        <button class="button button--quiet" type="button" @click="load">重新加载</button>
      </div>

      <div v-else-if="state === 'locked' && wall" class="unlock-sealed">
        <h1>还没到拆礼物的时间</h1>
        <p>这份礼物会在 {{ formatShanghaiDate(wall.unlockAt) }} 开启。</p>
        <RouterLink class="button button--quiet" :to="`/wall/${wall.id}`">
          回到管理页
        </RouterLink>
      </div>

      <div v-else-if="state === 'empty'" class="empty-state">
        <h1>树上一封信也没有</h1>
        <p>等朋友留下第一条祝福，再回来拆开它。</p>
        <RouterLink v-if="wall" class="button button--quiet" :to="`/wall/${wall.id}`">
          回到管理页
        </RouterLink>
      </div>

      <template v-else-if="wall">
        <section
          v-if="phase === 'sealed' || phase === 'opening'"
          class="unlock-sealed unlock-sealed--with-tree"
        >
          <div class="unlock-sealed__copy">
            <p class="unlock-sealed__number">{{ messages.length }}</p>
            <h1>{{ phase === 'opening' ? '正在点亮树上的祝福' : '一份礼物，等你亲手打开' }}</h1>
            <p>
              {{
                phase === 'opening'
                  ? '灯串一层层亮起，第一封祝福马上出现。'
                  : '来自朋友的祝福已经藏在树里。现在，一封一封地读吧。'
              }}
            </p>
            <button
              v-if="phase === 'sealed'"
              class="button button--primary"
              type="button"
              @click="openGift"
            >
              开启我的圣诞礼物
            </button>
          </div>
          <TreeScene
            :title="wall.title"
            :message-count="messages.length"
            :decorations="[]"
            :locked="true"
            :theme="theme"
            :ceremony="phase === 'opening' ? 'opening' : 'inviting'"
          />
        </section>

        <section v-else-if="phase === 'reading' && current" class="unlock-reader">
          <header class="unlock-reader__header">
            <div>
              <p class="status-line">{{ wall.title }}</p>
              <h1>第 {{ progress }} 封祝福</h1>
            </div>
            <p class="reader-progress">
              {{ progress }} / {{ messages.length }}
            </p>
          </header>

          <article :key="current.id" class="blessing-card" aria-live="polite">
            <blockquote>{{ current.content }}</blockquote>
            <footer>
              <strong>{{ current.senderName || '匿名好友' }}</strong>
              <time :datetime="current.createdAt">
                {{ formatShanghaiDate(current.createdAt) }}
              </time>
            </footer>
          </article>

          <div class="reader-actions">
            <button
              class="button button--quiet"
              type="button"
              :disabled="currentIndex === 0"
              @click="previous"
            >
              上一封
            </button>
            <button
              class="button button--primary"
              type="button"
              :disabled="opening"
              @click="next"
            >
              {{
                currentIndex === messages.length - 1
                  ? '读完这份礼物'
                  : opening
                    ? '正在打开'
                    : '下一封'
              }}
            </button>
            <button
              v-if="!confirmDelete"
              class="button button--quiet"
              type="button"
              @click="confirmDelete = true"
            >
              删除留言
            </button>
          </div>

          <div v-if="confirmDelete" class="delete-confirmation" role="alert">
            <p>删除后这封祝福会从树和列表中移除。</p>
            <div class="report-actions">
              <button
                class="button button--quiet"
                type="button"
                :disabled="deleting"
                @click="removeCurrent"
              >
                {{ deleting ? '正在删除' : '确认删除' }}
              </button>
              <button class="button button--quiet" type="button" @click="confirmDelete = false">
                取消
              </button>
            </div>
          </div>

          <p v-if="error" class="notice notice--error" role="alert">{{ error }}</p>
        </section>

        <section v-else class="unlock-complete">
          <p class="unlock-sealed__number">{{ messages.length }}</p>
          <h1>这份礼物，你已经全部读完了</h1>
          <p>祝福会一直留在这里，想她的时候可以再回来看看。</p>
          <div class="action-row">
            <button class="button button--primary" type="button" @click="openGift">
              再次回顾
            </button>
            <RouterLink class="button button--quiet" :to="`/wall/${wall.id}`">
              回到管理页
            </RouterLink>
          </div>
        </section>
      </template>
    </main>
  </AppShell>
</template>

