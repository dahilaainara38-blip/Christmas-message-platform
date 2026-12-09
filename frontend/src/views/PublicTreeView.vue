<script setup lang="ts">
import { computed, nextTick, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import AppShell from '../components/AppShell.vue'
import CaptchaDialog from '../components/CaptchaDialog.vue'
import CountdownTimer from '../components/CountdownTimer.vue'
import TreeScene from '../components/TreeScene.vue'
import { ApiError, api } from '../lib/api'
import { formatShanghaiDate } from '../lib/format'
import type { PublicWall } from '../lib/types'

const route = useRoute()
const wall = ref<PublicWall | null>(null)
const state = ref<'loading' | 'ready' | 'error'>('loading')
const loadError = ref('')
const dialog = ref<HTMLDialogElement | null>(null)
const captchaDialog = ref<InstanceType<typeof CaptchaDialog> | null>(null)
const content = ref('')
const senderName = ref('')
const displayMode = ref<'ANONYMOUS' | 'NAMED'>('ANONYMOUS')
const submitting = ref(false)
const submitError = ref('')
const submitSuccess = ref('')
const shareStatus = ref('')
const submitForm = () => {
  void submitMessage()
}

const shareCode = computed(() => String(route.params.shareCode))
const shareUrl = computed(() => window.location.href)

async function load() {
  state.value = 'loading'
  loadError.value = ''
  try {
    wall.value = await api.publicWall(shareCode.value)
    state.value = 'ready'
  } catch (reason) {
    loadError.value =
      reason instanceof ApiError ? reason.message : '这棵圣诞树暂时没有加载出来。'
    state.value = 'error'
  }
}

async function openComposer() {
  submitError.value = ''
  submitSuccess.value = ''
  await nextTick()
  if (dialog.value && !dialog.value.open) {
    dialog.value.showModal()
  }
}

function closeComposer() {
  dialog.value?.close()
}

async function submitMessage(captchaToken?: string) {
  submitError.value = ''
  submitting.value = true
  try {
    const result = await api.submitMessage(
      shareCode.value,
      {
        content: content.value,
        senderName: senderName.value,
        displayMode: displayMode.value,
      },
      captchaToken,
    )
    content.value = ''
    senderName.value = ''
    displayMode.value = 'ANONYMOUS'
    submitSuccess.value = result.decoration
      ? `祝福已经挂上树，现在是第 ${result.messageCount} 份。`
      : '祝福已提交，正在等待内容确认。'
    closeComposer()
    await load()
  } catch (reason) {
    if (
      reason instanceof ApiError &&
      (reason.code === 'CAPTCHA_REQUIRED' || reason.code === 'CAPTCHA_INVALID')
    ) {
      closeComposer()
      submitError.value = ''
      captchaDialog.value?.open()
    } else {
      submitError.value =
        reason instanceof ApiError ? reason.message : '祝福没有送出去，请稍后再试。'
    }
  } finally {
    submitting.value = false
  }
}

async function copyShareLink() {
  shareStatus.value = ''
  try {
    await navigator.clipboard.writeText(shareUrl.value)
    shareStatus.value = '链接已复制。'
  } catch {
    shareStatus.value = '复制没有成功，请手动复制地址。'
  }
}

onMounted(load)
</script>

<template>
  <AppShell>
    <main class="section-shell public-tree-page">
      <div v-if="state === 'loading'" class="skeleton-stack">
        <div class="skeleton-row skeleton-row--tall"></div>
        <div class="skeleton-row"></div>
      </div>

      <div v-else-if="state === 'error'" class="empty-state">
        <h1>没有找到这棵树</h1>
        <p>{{ loadError }}</p>
        <RouterLink class="button button--quiet" to="/">回到首页</RouterLink>
      </div>

      <template v-else-if="wall">
        <section class="public-tree-hero">
          <div class="public-tree-copy">
            <h1>{{ wall.title }}</h1>
            <p v-if="wall.intro" class="lead">{{ wall.intro }}</p>
            <p class="status-line">{{ wall.locked ? '祝福仍在树上等待' : '祝福已经可以开启' }}</p>
            <p class="public-tree-copy__count">
              <strong>{{ wall.messageCount }}</strong>
              份来自朋友的祝福
            </p>
            <CountdownTimer :target="wall.unlockAt" />
            <p v-if="wall.locked" class="privacy-note">
              在 {{ formatShanghaiDate(wall.unlockAt) }} 之前，留言内容只属于等待。
            </p>
            <div class="action-row">
              <button
                v-if="wall.acceptingMessages"
                class="button button--primary"
                type="button"
                @click="openComposer"
              >
                留下一份祝福
              </button>
              <button v-else class="button button--quiet" type="button" disabled>
                这棵树已经停止接收祝福
              </button>
              <button class="button button--quiet" type="button" @click="copyShareLink">
                分享这棵树
              </button>
            </div>
            <p class="field-help" aria-live="polite">{{ shareStatus }}</p>
            <p v-if="submitSuccess" class="notice notice--success" role="status">
              {{ submitSuccess }}
            </p>
          </div>

          <TreeScene
            :title="wall.title"
            :decorations="wall.decorations"
            :message-count="wall.messageCount"
            :locked="wall.locked"
          />
        </section>

        <section class="tree-note">
          <h2>每一枚装饰，都是一句话。</h2>
          <p>
            祝福数量与装饰会随着朋友参与而增加，文字内容不会通过公开页面泄漏。
          </p>
        </section>
      </template>
    </main>

    <dialog ref="dialog" class="message-dialog" aria-labelledby="message-dialog-title">
      <form method="dialog" class="dialog-close-row">
        <button class="text-button" type="submit">关闭</button>
      </form>
      <h2 id="message-dialog-title">写下一份祝福</h2>
      <p>对方会在解锁那天读到它。</p>

      <form novalidate @submit.prevent="submitForm">
        <div class="field">
          <label for="message-content">祝福</label>
          <textarea
            id="message-content"
            v-model="content"
            name="content"
            maxlength="500"
            rows="6"
            required
            :aria-invalid="Boolean(submitError)"
          ></textarea>
          <p class="field-help">{{ content.length }} / 500</p>
        </div>

        <fieldset class="message-identity">
          <legend>怎么署名</legend>
          <label>
            <input v-model="displayMode" type="radio" name="displayMode" value="ANONYMOUS" />
            匿名好友
          </label>
          <label>
            <input v-model="displayMode" type="radio" name="displayMode" value="NAMED" />
            显示昵称
          </label>
        </fieldset>

        <div v-if="displayMode === 'NAMED'" class="field">
          <label for="sender-name">你的昵称</label>
          <input
            id="sender-name"
            v-model="senderName"
            name="senderName"
            type="text"
            maxlength="20"
            autocomplete="nickname"
            required
          />
        </div>

        <p v-if="submitError" class="notice notice--error" role="alert">{{ submitError }}</p>

        <button
          class="button button--primary button--full"
          type="submit"
          :disabled="submitting"
          style="white-space: nowrap"
        >
          {{ submitting ? '送出中' : '挂上圣诞树' }}
        </button>
      </form>
    </dialog>
    <CaptchaDialog ref="captchaDialog" @verified="submitMessage" />
  </AppShell>
</template>
