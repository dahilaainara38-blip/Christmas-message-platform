<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import AppShell from '../components/AppShell.vue'
import { ApiError, api } from '../lib/api'
import { formatShanghaiDate } from '../lib/format'
import type { QuarantinedMessage } from '../lib/types'
import { useAuth } from '../stores/auth'

const auth = useAuth()
const router = useRouter()
const state = ref<'loading' | 'ready' | 'error'>('loading')
const messages = ref<QuarantinedMessage[]>([])
const error = ref('')
const notice = ref('')
const busyId = ref<string | null>(null)
const reasons = reactive<Record<string, string>>({})
const reasonLabels: Record<string, string> = {
  BLOCKED_TERM: '命中敏感词',
  TOO_MANY_LINKS: '链接数量过多',
  REPEATED_CHARACTERS: '重复字符过多',
}

function reasonLabel(code: string | null): string {
  return code ? reasonLabels[code] ?? '需要人工复核' : '需要人工复核'
}

async function load() {
  state.value = 'loading'
  error.value = ''
  try {
    const user = await auth.restore()
    if (!user) {
      await router.replace('/login?redirect=/admin')
      return
    }
    if (user.role !== 'ADMIN') {
      await router.replace('/dashboard')
      return
    }
    messages.value = await api.quarantineQueue()
    for (const message of messages.value) {
      reasons[message.id] ??= '人工复核后允许展示'
    }
    state.value = 'ready'
  } catch (reason) {
    error.value =
      reason instanceof ApiError ? reason.message : '审核队列暂时没有加载出来。'
    state.value = 'error'
  }
}

async function decide(message: QuarantinedMessage, decision: 'approve' | 'reject') {
  busyId.value = message.id
  error.value = ''
  notice.value = ''
  try {
    const reason =
      reasons[message.id]?.trim() ||
      (decision === 'approve' ? '人工复核后允许展示' : '内容不符合社区规范')
    if (decision === 'approve') {
      await api.approveMessage(message.id, reason)
      notice.value = '留言已批准，并已重新挂上圣诞树。'
    } else {
      await api.rejectMessage(message.id, reason)
      notice.value = '留言已拒绝，不会进入公开树。'
    }
    await load()
  } catch (reason) {
    error.value =
      reason instanceof ApiError ? reason.message : '审核操作没有完成，请稍后再试。'
  } finally {
    busyId.value = null
  }
}

onMounted(load)
</script>

<template>
  <AppShell>
    <main class="section-shell admin-page">
      <header class="page-heading">
        <div>
          <h1>内容审核</h1>
          <p>仅处理被规则隔离的留言。批准后才会计数并挂上圣诞树。</p>
        </div>
        <button class="button button--quiet" type="button" @click="load">刷新队列</button>
      </header>

      <div v-if="state === 'loading'" class="skeleton-stack">
        <div class="skeleton-row"></div>
        <div class="skeleton-row"></div>
      </div>

      <div v-else-if="state === 'error'" class="empty-state">
        <h2>审核队列没有打开</h2>
        <p>{{ error }}</p>
        <button class="button button--quiet" type="button" @click="load">重新加载</button>
      </div>

      <div v-else-if="messages.length === 0" class="empty-state">
        <h2>没有待审核留言</h2>
        <p>所有已提交内容都已处理。新的高风险留言会出现在这里。</p>
      </div>

      <ol v-else class="review-list">
        <li v-for="message in messages" :key="message.id" class="review-item">
          <div class="review-item__heading">
            <div>
              <h2>{{ message.wallTitle }}</h2>
              <p>
                {{ message.senderName || '匿名好友' }}
                提交于 {{ formatShanghaiDate(message.createdAt) }}
              </p>
            </div>
            <p class="review-reason">{{ reasonLabel(message.reasonCode) }}</p>
          </div>

          <blockquote>{{ message.content }}</blockquote>

          <div class="field">
            <label :for="`reason-${message.id}`">审核备注</label>
            <input
              :id="`reason-${message.id}`"
              v-model="reasons[message.id]"
              type="text"
              maxlength="500"
            />
          </div>

          <div class="review-actions">
            <button
              class="button button--primary"
              type="button"
              :disabled="busyId === message.id"
              @click="decide(message, 'approve')"
            >
              {{ busyId === message.id ? '处理中' : '批准并挂树' }}
            </button>
            <button
              class="button button--quiet"
              type="button"
              :disabled="busyId === message.id"
              @click="decide(message, 'reject')"
            >
              拒绝留言
            </button>
          </div>
        </li>
      </ol>

      <p v-if="notice" class="notice notice--success" role="status">{{ notice }}</p>
      <p v-if="error" class="notice notice--error" role="alert">{{ error }}</p>
    </main>
  </AppShell>
</template>
