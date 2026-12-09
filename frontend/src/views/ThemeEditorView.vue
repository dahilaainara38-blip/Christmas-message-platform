<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppShell from '../components/AppShell.vue'
import ThemePicker from '../components/ThemePicker.vue'
import TreeScene from '../components/TreeScene.vue'
import { ApiError, api, isUnauthorized } from '../lib/api'
import {
  configFromSelection,
  sameSelection,
  selectionFromTheme,
} from '../lib/theme'
import type { ThemeSelection, WallDetail, WallTheme } from '../lib/types'
import { useAuth } from '../stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuth()
const wall = ref<WallDetail | null>(null)
const wallTheme = ref<WallTheme | null>(null)
const selection = ref<ThemeSelection>(selectionFromTheme(null))
const state = ref<'loading' | 'ready' | 'error'>('loading')
const error = ref('')
const notice = ref('')
const saving = ref(false)

const wallId = computed(() => String(route.params.wallId))
const previewTheme = computed(() => configFromSelection(selection.value))
const dirty = computed(() =>
  wallTheme.value
    ? !sameSelection(selection.value, selectionFromTheme(wallTheme.value.config))
    : false,
)

async function load() {
  state.value = 'loading'
  error.value = ''
  try {
    const user = await auth.restore()
    if (!user) {
      await router.replace(`/login?redirect=/wall/${wallId.value}/theme`)
      return
    }
    const [detail, theme] = await Promise.all([
      api.wall(wallId.value),
      api.wallTheme(wallId.value),
    ])
    wall.value = detail
    wallTheme.value = theme
    selection.value = selectionFromTheme(theme.config)
    state.value = 'ready'
  } catch (reason) {
    if (isUnauthorized(reason)) {
      await router.replace(`/login?redirect=/wall/${wallId.value}/theme`)
      return
    }
    error.value =
      reason instanceof ApiError ? reason.message : '主题编辑器暂时没有加载出来。'
    state.value = 'error'
  }
}

async function save() {
  if (!wallTheme.value || !dirty.value) return
  saving.value = true
  error.value = ''
  notice.value = ''
  try {
    wallTheme.value = await api.updateWallTheme(wallId.value, selection.value)
    selection.value = selectionFromTheme(wallTheme.value.config)
    notice.value = '主题已经保存，新的场景会立即出现在公开树上。'
  } catch (reason) {
    error.value =
      reason instanceof ApiError ? reason.message : '主题没有保存成功，请稍后再试。'
  } finally {
    saving.value = false
  }
}

function resetTheme() {
  if (!wallTheme.value) return
  selection.value = selectionFromTheme(wallTheme.value.defaultConfig)
  notice.value = ''
  error.value = ''
}

onMounted(load)
</script>

<template>
  <AppShell>
    <main class="section-shell theme-editor-page">
      <div v-if="state === 'loading'" class="skeleton-stack">
        <div class="skeleton-row skeleton-row--tall"></div>
      </div>

      <div v-else-if="state === 'error'" class="empty-state">
        <h1>主题编辑器暂时没有打开</h1>
        <p>{{ error }}</p>
        <button class="button button--quiet" type="button" @click="load">重新加载</button>
      </div>

      <template v-else-if="wall && wallTheme">
        <header class="page-heading theme-editor-heading">
          <div>
            <h1>给这棵树换一种夜色</h1>
            <p>场景、配色与树顶装饰会同步到公开树，也会用于创建页的实时预览。</p>
          </div>
          <RouterLink class="button button--quiet" :to="`/wall/${wall.id}`">
            回到管理页
          </RouterLink>
        </header>

        <div class="editor-layout">
          <section class="form-panel" aria-labelledby="theme-picker-title">
            <h2 id="theme-picker-title">这棵树的气质</h2>
            <ThemePicker
              v-model="selection"
              :options="wallTheme.options"
              :disabled="saving"
            />

            <p v-if="error" class="notice notice--error" role="alert">{{ error }}</p>
            <p v-if="notice" class="notice notice--success" role="status">{{ notice }}</p>

            <div class="action-row theme-editor-actions">
              <button
                class="button button--primary"
                type="button"
                :disabled="saving || !dirty"
                @click="save"
              >
                {{ saving ? '保存中' : dirty ? '保存主题' : '主题已保存' }}
              </button>
              <button class="button button--quiet" type="button" :disabled="saving" @click="resetTheme">
                恢复默认
              </button>
            </div>
          </section>

          <aside class="preview-panel theme-preview" aria-labelledby="theme-preview-title">
            <div class="preview-panel__heading">
              <p id="theme-preview-title">公开树预览</p>
              <p>{{ dirty ? '尚未保存' : '已同步' }}</p>
            </div>
            <TreeScene
              :title="wall.title"
              :message-count="wall.messageCount"
              :decorations="[]"
              :locked="wall.locked"
              :theme="previewTheme"
              compact
            />
            <div class="preview-copy">
              <h2>{{ wall.title }}</h2>
              <p>{{ wall.intro || '朋友会在这一页留下祝福。' }}</p>
            </div>
          </aside>
        </div>
      </template>
    </main>
  </AppShell>
</template>
