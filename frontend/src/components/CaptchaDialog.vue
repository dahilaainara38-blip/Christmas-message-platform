<script setup lang="ts">
import { nextTick, ref } from 'vue'
import { ApiError, api } from '../lib/api'
import type { CaptchaChallenge } from '../lib/types'

const emit = defineEmits<{
  verified: [token: string]
  closed: []
}>()

const dialog = ref<HTMLDialogElement | null>(null)
const challenge = ref<CaptchaChallenge | null>(null)
const answer = ref('')
const loading = ref(false)
const verifying = ref(false)
const error = ref('')

async function open() {
  answer.value = ''
  challenge.value = null
  error.value = ''
  loading.value = true
  await nextTick()
  if (dialog.value && !dialog.value.open) {
    dialog.value.showModal()
  }
  try {
    challenge.value = await api.captchaChallenge()
  } catch (reason) {
    error.value =
      reason instanceof ApiError ? reason.message : '验证码暂时无法加载，请稍后重试。'
  } finally {
    loading.value = false
  }
}

async function verify() {
  if (!challenge.value) return
  verifying.value = true
  error.value = ''
  try {
    const result = await api.verifyCaptcha(challenge.value.challengeId, answer.value)
    dialog.value?.close()
    emit('verified', result.token)
  } catch (reason) {
    error.value =
      reason instanceof ApiError ? reason.message : '验证没有通过，请重新获取题目。'
    answer.value = ''
  } finally {
    verifying.value = false
  }
}

function onClose() {
  emit('closed')
}

defineExpose({ open })
</script>

<template>
  <dialog ref="dialog" class="captcha-dialog" aria-labelledby="captcha-title" @close="onClose">
    <form method="dialog" class="dialog-close-row">
      <button class="text-button" type="submit">关闭</button>
    </form>

    <h2 id="captcha-title">完成安全验证</h2>
    <p>验证码只用于确认这次操作，不会改变你的账户状态。</p>

    <div v-if="loading" class="captcha-loading">正在准备验证码…</div>
    <form v-else-if="challenge" class="captcha-form" @submit.prevent="verify">
      <p class="captcha-question">{{ challenge.prompt }}</p>
      <div class="field">
        <label for="captcha-answer">答案</label>
        <input
          id="captcha-answer"
          v-model="answer"
          name="captchaAnswer"
          type="text"
          inputmode="numeric"
          autocomplete="off"
          required
          autofocus
        />
      </div>
      <p v-if="error" class="notice notice--error" role="alert">{{ error }}</p>
      <button class="button button--primary button--full" type="submit" :disabled="verifying">
        {{ verifying ? '正在验证' : '确认并继续' }}
      </button>
    </form>
    <div v-else class="captcha-error">
      <p class="notice notice--error" role="alert">{{ error }}</p>
      <button class="button button--quiet" type="button" @click="open">重新获取</button>
    </div>
  </dialog>
</template>
