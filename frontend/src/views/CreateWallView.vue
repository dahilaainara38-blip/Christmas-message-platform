<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import AppShell from '../components/AppShell.vue'
import ThemePicker from '../components/ThemePicker.vue'
import TreeScene from '../components/TreeScene.vue'
import { ApiError, api, isUnauthorized } from '../lib/api'
import {
  configFromSelection,
  DEFAULT_THEME_OPTIONS,
  selectionFromTheme,
} from '../lib/theme'
import type { ThemeOptions, ThemeSelection } from '../lib/types'
import { useAuth } from '../stores/auth'

const auth = useAuth()
const router = useRouter()

function defaultUnlockAt(): string {
  const now = new Date()
  const currentYear = now.getFullYear()
  const thisChristmas = new Date(`${currentYear}-12-25T00:00`)
  const date = thisChristmas > now
    ? thisChristmas
    : new Date(`${currentYear + 1}-12-25T00:00`)
  const offset = date.getTimezoneOffset()
  return new Date(date.getTime() - offset * 60_000).toISOString().slice(0, 16)
}

const title = ref('给你的一棵圣诞树')
const recipientName = ref('')
const intro = ref('愿所有美好，都在圣诞节如约而至。')
const unlockAt = ref(defaultUnlockAt())
const loading = ref(false)
const error = ref('')
const fieldErrors = ref<Record<string, string>>({})
const themeOptions = ref<ThemeOptions>(DEFAULT_THEME_OPTIONS)
const themeSelection = ref<ThemeSelection>(selectionFromTheme(null))
const themeReady = ref(false)

const previewTitle = computed(() => title.value.trim() || '你的圣诞树')
const subject = computed(() => recipientName.value.trim() || '重要的人')
const previewTheme = computed(() => configFromSelection(themeSelection.value))

async function submit() {
  error.value = ''
  fieldErrors.value = {}
  loading.value = true
  try {
    const user = await auth.restore()
    if (!user) {
      await router.push('/login?redirect=/create')
      return
    }
    const wall = await api.createWall({
      title: title.value,
      recipientName: recipientName.value,
      intro: intro.value,
      unlockAt: new Date(unlockAt.value).toISOString(),
    })
    await api.updateWallTheme(wall.id, themeSelection.value)
    await api.publishWall(wall.id)
    await router.push(`/wall/${wall.id}`)
  } catch (reason) {
    if (isUnauthorized(reason)) {
      await router.push('/login?redirect=/create')
      return
    }
    if (reason instanceof ApiError) {
      error.value = reason.message
      fieldErrors.value = reason.details
    } else {
      error.value = '圣诞树没有创建成功，请稍后再试。'
    }
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  try {
    const user = await auth.restore()
    if (!user) {
      await router.replace('/login?redirect=/create')
      return
    }
  } catch {
    error.value = '登录状态暂时无法确认。'
    return
  }

  try {
    const template = await api.themeTemplate()
    themeOptions.value = template.options
    themeSelection.value = selectionFromTheme(template.defaultConfig)
  } catch {
    // The fallback options mirror the active template and keep creation usable.
  } finally {
    themeReady.value = true
  }
})
</script>

<template>
  <AppShell>
    <main class="section-shell create-page">
      <header class="page-heading">
        <div>
          <h1>种下一棵树</h1>
          <p>写给 {{ subject }}。发布后，把链接交给朋友。</p>
        </div>
      </header>

      <div class="editor-layout">
        <section class="form-panel" aria-labelledby="create-form-title">
          <h2 id="create-form-title">这份礼物叫什么</h2>
          <form novalidate @submit.prevent="submit">
            <div class="field">
              <label for="wall-title">树的名字</label>
              <input
                id="wall-title"
                v-model="title"
                name="title"
                type="text"
                maxlength="60"
                required
                :aria-invalid="Boolean(fieldErrors.title)"
              />
              <p v-if="fieldErrors.title" class="field-error">{{ fieldErrors.title }}</p>
            </div>
            <div class="field">
              <label for="recipient-name">送给谁</label>
              <input
                id="recipient-name"
                v-model="recipientName"
                name="recipientName"
                type="text"
                maxlength="40"
                placeholder="可以留空"
                :aria-invalid="Boolean(fieldErrors.recipientName)"
              />
              <p v-if="fieldErrors.recipientName" class="field-error">
                {{ fieldErrors.recipientName }}
              </p>
            </div>
            <div class="field">
              <label for="wall-intro">邀请里的一句话</label>
              <textarea
                id="wall-intro"
                v-model="intro"
                name="intro"
                maxlength="160"
                rows="4"
                :aria-invalid="Boolean(fieldErrors.intro)"
              ></textarea>
              <p class="field-help">{{ intro.length }} / 160</p>
            </div>
            <div class="field">
              <label for="unlock-at">哪一天可以打开</label>
              <input
                id="unlock-at"
                v-model="unlockAt"
                name="unlockAt"
                type="datetime-local"
                required
                :aria-invalid="Boolean(fieldErrors.unlockAt)"
              />
              <p class="field-help">以服务器时间为准。收到第一条祝福后只能延后。</p>
            </div>

            <ThemePicker
              v-model="themeSelection"
              :options="themeOptions"
              :disabled="!themeReady || loading"
            />

            <p v-if="error" class="notice notice--error" role="alert">{{ error }}</p>

            <button
              class="button button--primary button--full"
              type="submit"
              :disabled="loading || !themeReady"
              style="white-space: nowrap"
            >
              {{ loading ? '发布中' : '发布圣诞树' }}
            </button>
          </form>
        </section>

        <aside class="preview-panel" aria-labelledby="preview-title">
          <div class="preview-panel__heading">
            <p id="preview-title">实时预览</p>
            <p>{{ subject }}会看到这棵树</p>
          </div>
          <TreeScene
            :title="previewTitle"
            :message-count="0"
            :decorations="[]"
            :locked="true"
            :theme="previewTheme"
            compact
          />
          <div class="preview-copy">
            <h2>{{ previewTitle }}</h2>
            <p>{{ intro || '等你写下一句邀请。' }}</p>
          </div>
        </aside>
      </div>
    </main>
  </AppShell>
</template>
