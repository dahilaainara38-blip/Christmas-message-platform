<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppShell from '../components/AppShell.vue'
import CountdownTimer from '../components/CountdownTimer.vue'
import ShareDialog from '../components/ShareDialog.vue'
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
const state = ref<'loading' | 'locked' | 'unlocked' | 'error'>('loading')
const error = ref('')
const actionBusy = ref(false)
const shareDialog = ref<InstanceType<typeof ShareDialog> | null>(null)
const reportingId = ref<string | null>(null)
const reportReason = ref<'INAPPROPRIATE' | 'SPAM' | 'PRIVACY' | 'OTHER'>('INAPPROPRIATE')
const reportDetail = ref('')
const reportBusy = ref(false)
const reportNotice = ref('')
const reportError = ref('')

const wallId = computed(() => String(route.params.wallId))
const shareUrl = computed(() =>
  wall.value ? new URL(`/share/${wall.value.shareCode}`, window.location.origin).toString() : '',
)

async function load() {
  state.value = 'loading'
  error.value = ''
  try {
    const user = await auth.restore()
    if (!user) {
      await router.replace(`/login?redirect=/wall/${wallId.value}`)
      return
    }
    wall.value = await api.wall(wallId.value)
    theme.value = (await api.wallTheme(wallId.value)).config
    if (wall.value.locked) {
      state.value = 'locked'
      return
    }
    messages.value = await api.ownerMessages(wallId.value)
    state.value = 'unlocked'
  } catch (reason) {
    if (isUnauthorized(reason)) {
      await router.replace(`/login?redirect=/wall/${wallId.value}`)
      return
    }
    error.value = reason instanceof ApiError ? reason.message : '留言墙暂时没有加载出来。'
    state.value = 'error'
  }
}

function openShare() {
  shareDialog.value?.open()
}

async function toggleAccepting() {
  if (!wall.value) return
  actionBusy.value = true
  error.value = ''
  try {
    wall.value = await api.setAccepting(wallId.value, !wall.value.acceptingMessages)
  } catch (reason) {
    error.value = reason instanceof ApiError ? reason.message : '留言状态没有更新。'
  } finally {
    actionBusy.value = false
  }
}

async function submitReport(messageId: string) {
  reportBusy.value = true
  reportNotice.value = ''
  reportError.value = ''
  try {
    await api.reportMessage(
      wallId.value,
      messageId,
      reportReason.value,
      reportDetail.value,
    )
    reportNotice.value = '举报已提交，运营人员会尽快处理。'
    reportingId.value = null
    reportDetail.value = ''
    reportReason.value = 'INAPPROPRIATE'
  } catch (reason) {
    reportError.value =
      reason instanceof ApiError ? reason.message : '举报没有提交成功，请稍后再试。'
  } finally {
    reportBusy.value = false
  }
}

onMounted(load)
</script>

<template>
  <AppShell>
    <main class="section-shell manage-page">
      <div v-if="state === 'loading'" class="skeleton-stack">
        <div class="skeleton-row"></div>
        <div class="skeleton-row"></div>
      </div>

      <div v-else-if="state === 'error'" class="empty-state">
        <h1>这棵树暂时没有打开</h1>
        <p>{{ error }}</p>
        <RouterLink class="button button--quiet" to="/dashboard">回到我的树</RouterLink>
      </div>

      <template v-else-if="wall">
        <header class="manage-heading">
          <div>
            <h1>{{ wall.title }}</h1>
            <p v-if="wall.intro">{{ wall.intro }}</p>
            <p class="status-line">{{ wall.lifecycleStatus === 'PUBLISHED' ? '已分享' : '草稿' }}</p>
          </div>
          <div class="manage-heading__actions">
            <RouterLink class="button button--quiet" :to="`/tree/${wall.shareCode}`">
              打开公开树
            </RouterLink>
            <RouterLink class="button button--quiet" :to="`/wall/${wall.id}/theme`">
              编辑主题
            </RouterLink>
            <RouterLink
              v-if="!wall.locked"
              class="button button--primary"
              :to="`/wall/${wall.id}/gift`"
            >
              开启祝福
            </RouterLink>
          </div>
        </header>

        <div class="manage-grid">
          <TreeScene
            :title="wall.title"
            :message-count="wall.messageCount"
            :decorations="[]"
            :locked="wall.locked"
            :theme="theme"
            compact
          />

          <section class="manage-summary" aria-labelledby="manage-summary-title">
            <h2 id="manage-summary-title">收到的祝福</h2>
            <p class="manage-count">{{ wall.messageCount }}</p>
            <p v-if="wall.locked">
              内容会在 {{ formatShanghaiDate(wall.unlockAt) }} 解锁。在此之前，树主也无法查看。
            </p>
            <p v-else>祝福已经解锁，可以在下方重新阅读。</p>
            <CountdownTimer :target="wall.unlockAt" />

            <div class="share-box">
              <label for="share-link">公开分享链接</label>
              <div class="inline-control">
                <input id="share-link" :value="shareUrl" type="text" readonly />
                <button class="button button--quiet" type="button" @click="openShare">
                  分享和保存
                </button>
              </div>
            </div>

            <button
              class="button button--quiet"
              type="button"
              :disabled="actionBusy"
              style="white-space: nowrap"
              @click="toggleAccepting"
            >
              {{ wall.acceptingMessages ? '关闭留言' : '开启留言' }}
            </button>
          </section>
        </div>

        <section v-if="state === 'locked'" class="locked-panel">
          <h2>礼物还没有拆开</h2>
          <p>数量和装饰会实时出现，祝福内容只在解锁后由你看到。</p>
        </section>

        <section v-else class="message-section" aria-labelledby="messages-title">
          <div class="section-title-row">
            <h2 id="messages-title">朋友留下的祝福</h2>
            <p>{{ messages.length }} 条</p>
          </div>
          <div v-if="messages.length === 0" class="empty-state">
            <h3>还没有收到祝福</h3>
            <p>把分享链接发出去，第一条祝福就会出现在树上。</p>
          </div>
          <ol v-else class="message-list">
            <li v-for="(message, index) in messages" :key="message.id" class="message-item">
              <p class="message-item__index">{{ String(index + 1).padStart(2, '0') }}</p>
              <div>
                <blockquote>{{ message.content }}</blockquote>
                <div v-if="reportingId === message.id" class="report-form">
                  <div class="field">
                    <label :for="`report-reason-${message.id}`">举报原因</label>
                    <select :id="`report-reason-${message.id}`" v-model="reportReason">
                      <option value="INAPPROPRIATE">不适宜的内容</option>
                      <option value="SPAM">垃圾或广告</option>
                      <option value="PRIVACY">涉及隐私</option>
                      <option value="OTHER">其他</option>
                    </select>
                  </div>
                  <div class="field">
                    <label :for="`report-detail-${message.id}`">补充说明</label>
                    <input
                      :id="`report-detail-${message.id}`"
                      v-model="reportDetail"
                      type="text"
                      maxlength="500"
                    />
                  </div>
                  <div class="report-actions">
                    <button
                      class="button button--primary"
                      type="button"
                      :disabled="reportBusy"
                      @click="submitReport(message.id)"
                    >
                      {{ reportBusy ? '提交中' : '提交举报' }}
                    </button>
                    <button class="button button--quiet" type="button" @click="reportingId = null">
                      取消
                    </button>
                  </div>
                  <p v-if="reportError" class="notice notice--error" role="alert">
                    {{ reportError }}
                  </p>
                </div>
              </div>
              <footer>
                <span>{{ message.senderName || '匿名好友' }}</span>
                <time :datetime="message.createdAt">{{ formatShanghaiDate(message.createdAt) }}</time>
                <button class="text-button" type="button" @click="reportingId = message.id">
                  举报
                </button>
              </footer>
            </li>
          </ol>
          <p v-if="reportNotice" class="notice notice--success" role="status">
            {{ reportNotice }}
          </p>
        </section>

        <p v-if="error" class="notice notice--error" role="alert">{{ error }}</p>
      </template>
    </main>
    <ShareDialog
      v-if="wall"
      ref="shareDialog"
      :share-code="wall.shareCode"
      :title="wall.title"
    />
  </AppShell>
</template>
