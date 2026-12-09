<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import AppShell from '../components/AppShell.vue'
import { ApiError, api } from '../lib/api'
import { formatShanghaiDate } from '../lib/format'
import type { AdminReport, QuarantinedMessage } from '../lib/types'
import { useAuth } from '../stores/auth'

const auth = useAuth()
const router = useRouter()
const state = ref<'loading' | 'ready' | 'error'>('loading')
const messages = ref<QuarantinedMessage[]>([])
const hiddenMessages = ref<QuarantinedMessage[]>([])
const reports = ref<AdminReport[]>([])
const error = ref('')
const notice = ref('')
const busyId = ref<string | null>(null)
const reasons = reactive<Record<string, string>>({})

const reasonLabels: Record<string, string> = {
  BLOCKED_TERM: '命中敏感词',
  TOO_MANY_LINKS: '链接数量过多',
  REPEATED_CHARACTERS: '重复字符过多',
  INAPPROPRIATE: '不适宜的内容',
  SPAM: '垃圾或广告',
  PRIVACY: '涉及隐私',
  OTHER: '其他问题',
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
    const [queue, hidden, openReports] = await Promise.all([
      api.quarantineQueue(),
      api.hiddenMessages(),
      api.openReports(),
    ])
    messages.value = queue
    hiddenMessages.value = hidden
    reports.value = openReports
    for (const message of [...queue, ...hidden]) {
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
      notice.value = '留言已批准，并已挂上圣诞树。'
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

async function restore(message: QuarantinedMessage) {
  busyId.value = message.id
  error.value = ''
  notice.value = ''
  try {
    await api.restoreMessage(
      message.id,
      reasons[message.id]?.trim() || '举报复核后恢复展示',
    )
    notice.value = '留言已恢复，并重新挂上圣诞树。'
    await load()
  } catch (reason) {
    error.value =
      reason instanceof ApiError ? reason.message : '留言恢复没有完成，请稍后再试。'
  } finally {
    busyId.value = null
  }
}

async function resolveReport(report: AdminReport, action: 'HIDE' | 'DISMISS') {
  busyId.value = report.id
  error.value = ''
  notice.value = ''
  try {
    await api.resolveReport(
      report.id,
      action,
      action === 'HIDE' ? '举报成立，隐藏留言' : '举报不成立，保留留言',
    )
    notice.value =
      action === 'HIDE'
        ? '举报已处理，留言已从公开树隐藏。'
        : '举报已驳回，留言继续展示。'
    await load()
  } catch (reason) {
    error.value =
      reason instanceof ApiError ? reason.message : '举报处置没有完成，请稍后再试。'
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
          <p>处理规则隔离、用户举报和已隐藏的留言。</p>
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

      <template v-else>
        <section class="admin-section" aria-labelledby="quarantine-title">
          <div class="section-title-row">
            <h2 id="quarantine-title">待审核留言</h2>
            <p>{{ messages.length }} 条</p>
          </div>
          <div v-if="messages.length === 0" class="empty-state">
            <h3>没有待审核留言</h3>
            <p>被规则隔离的新留言会出现在这里。</p>
          </div>
          <ol v-else class="review-list">
            <li v-for="message in messages" :key="message.id" class="review-item">
              <div class="review-item__heading">
                <div>
                  <h3>{{ message.wallTitle }}</h3>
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
        </section>

        <section class="admin-section" aria-labelledby="reports-title">
          <div class="section-title-row">
            <h2 id="reports-title">待处理举报</h2>
            <p>{{ reports.length }} 条</p>
          </div>
          <div v-if="reports.length === 0" class="empty-state">
            <h3>没有待处理举报</h3>
            <p>树主人提交的新举报会出现在这里。</p>
          </div>
          <ol v-else class="review-list">
            <li v-for="report in reports" :key="report.id" class="review-item">
              <div class="review-item__heading">
                <div>
                  <h3>{{ report.wallTitle }}</h3>
                  <p>
                    {{ reasonLabel(report.reasonCode) }}
                    · {{ formatShanghaiDate(report.createdAt) }}
                  </p>
                </div>
                <p class="review-reason">{{ report.messageStatus }}</p>
              </div>
              <blockquote>{{ report.content }}</blockquote>
              <p v-if="report.detail" class="review-detail">{{ report.detail }}</p>
              <div class="review-actions">
                <button
                  class="button button--primary"
                  type="button"
                  :disabled="busyId === report.id"
                  @click="resolveReport(report, 'HIDE')"
                >
                  隐藏留言
                </button>
                <button
                  class="button button--quiet"
                  type="button"
                  :disabled="busyId === report.id"
                  @click="resolveReport(report, 'DISMISS')"
                >
                  驳回举报
                </button>
              </div>
            </li>
          </ol>
        </section>

        <section class="admin-section" aria-labelledby="hidden-title">
          <div class="section-title-row">
            <h2 id="hidden-title">已隐藏留言</h2>
            <p>{{ hiddenMessages.length }} 条</p>
          </div>
          <div v-if="hiddenMessages.length === 0" class="empty-state">
            <h3>没有已隐藏留言</h3>
            <p>举报成立后被隐藏的内容会保留在这里，便于复核恢复。</p>
          </div>
          <ol v-else class="review-list">
            <li v-for="message in hiddenMessages" :key="message.id" class="review-item">
              <div class="review-item__heading">
                <div>
                  <h3>{{ message.wallTitle }}</h3>
                  <p>{{ formatShanghaiDate(message.createdAt) }}</p>
                </div>
                <p class="review-reason">已隐藏</p>
              </div>
              <blockquote>{{ message.content }}</blockquote>
              <div class="field">
                <label :for="`restore-${message.id}`">恢复备注</label>
                <input
                  :id="`restore-${message.id}`"
                  v-model="reasons[message.id]"
                  type="text"
                  maxlength="500"
                />
              </div>
              <button
                class="button button--quiet"
                type="button"
                :disabled="busyId === message.id"
                @click="restore(message)"
              >
                {{ busyId === message.id ? '处理中' : '恢复留言' }}
              </button>
            </li>
          </ol>
        </section>

        <p v-if="notice" class="notice notice--success" role="status">{{ notice }}</p>
        <p v-if="error" class="notice notice--error" role="alert">{{ error }}</p>
      </template>
    </main>
  </AppShell>
</template>
