<script setup lang="ts">
import { computed, nextTick, ref } from 'vue'

const props = defineProps<{
  shareCode: string
  title: string
}>()

const dialog = ref<HTMLDialogElement | null>(null)
const copyStatus = ref('')
const posterFailed = ref(false)
const canSystemShare = 'share' in navigator
const shareUrl = computed(() =>
  new URL(`/share/${props.shareCode}`, window.location.origin).toString(),
)
const posterUrl = computed(
  () => `/api/v1/public/walls/${props.shareCode}/share/poster`,
)
const qrUrl = computed(
  () => `/api/v1/public/walls/${props.shareCode}/share/qr`,
)

async function open() {
  copyStatus.value = ''
  posterFailed.value = false
  await nextTick()
  dialog.value?.showModal()
}

async function copyLink() {
  try {
    await navigator.clipboard.writeText(shareUrl.value)
    copyStatus.value = '分享链接已复制。'
  } catch {
    copyStatus.value = '复制失败，请手动选择链接。'
  }
}

async function systemShare() {
  if (!navigator.share) {
    await copyLink()
    return
  }
  try {
    await navigator.share({
      title: props.title,
      text: '我有一棵圣诞树，想邀请你来留下祝福。',
      url: shareUrl.value,
    })
    copyStatus.value = '分享面板已打开。'
  } catch {
    copyStatus.value = ''
  }
}

defineExpose({ open })
</script>

<template>
  <dialog ref="dialog" class="share-dialog" aria-labelledby="share-title">
    <form method="dialog" class="dialog-close-row">
      <button class="text-button" type="submit">关闭</button>
    </form>
    <h2 id="share-title">分享这棵圣诞树</h2>
    <p>把邀请发给重要的人，等他们在树上留下祝福。</p>

    <div class="share-preview">
      <img
        v-if="!posterFailed"
        :src="posterUrl"
        :alt="`${title}的分享海报`"
        width="1080"
        height="1440"
        @error="posterFailed = true"
      />
      <div v-else class="share-preview__fallback">
        <p>海报暂时没有生成出来，二维码和链接仍然可以使用。</p>
        <img :src="qrUrl" :alt="`${title}的访问二维码`" width="512" height="512" />
      </div>
    </div>

    <div class="field">
      <label for="share-dialog-url">公开分享链接</label>
      <input id="share-dialog-url" :value="shareUrl" type="text" readonly />
    </div>

    <div class="share-dialog__actions">
      <button class="button button--primary" type="button" @click="copyLink">复制链接</button>
      <button v-if="canSystemShare" class="button button--quiet" type="button" @click="systemShare">
        系统分享
      </button>
      <a
        class="button button--quiet"
        :href="qrUrl"
        :download="`${shareCode}-qr.png`"
      >
        保存二维码
      </a>
      <a
        class="button button--quiet"
        :href="posterUrl"
        :download="`${shareCode}-poster.png`"
      >
        保存海报
      </a>
    </div>

    <p class="field-help" aria-live="polite">{{ copyStatus }}</p>
  </dialog>
</template>

