<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { getPlatformStatus, type PlatformStatus } from '../lib/api'
import { formatShanghaiDate } from '../lib/format'

const apiStatus = ref<'checking' | 'online' | 'offline'>('checking')
const platform = ref<PlatformStatus | null>(null)
const controller = new AbortController()

onMounted(async () => {
  try {
    platform.value = await getPlatformStatus(controller.signal)
    apiStatus.value = 'online'
  } catch (error) {
    if (!(error instanceof DOMException && error.name === 'AbortError')) {
      apiStatus.value = 'offline'
    }
  }
})

onBeforeUnmount(() => controller.abort())
</script>

<template>
  <main class="landing-shell">
    <header class="topbar">
      <a class="brand" href="/" aria-label="Christmas Wish 首页">
        <span class="brand-mark" aria-hidden="true">✦</span>
        <span>Christmas Wish</span>
      </a>
      <nav aria-label="主导航">
        <a href="#plan">开发方案</a>
        <a href="#status">项目状态</a>
        <span class="preview-badge">Engineering preview</span>
      </nav>
    </header>

    <section class="hero">
      <div class="hero-copy">
        <p class="eyebrow">A WISH WORTH WAITING FOR</p>
        <h1>把没来得及说的话，<br /><em>留给圣诞节。</em></h1>
        <p class="lede">
          为重要的人种下一棵冬夜圣诞树。让朋友的祝福成为树上的光，
          在约定的那一天，一起拆开这份等待。
        </p>
        <div class="hero-actions">
          <a class="primary-action" href="#plan">查看工程基线 <span>→</span></a>
          <a class="quiet-action" href="#status">当前状态</a>
        </div>
        <dl class="hero-facts">
          <div>
            <dt>01</dt>
            <dd>创建专属圣诞树</dd>
          </div>
          <div>
            <dt>02</dt>
            <dd>邀请朋友留下祝福</dd>
          </div>
          <div>
            <dt>03</dt>
            <dd>圣诞夜统一拆封</dd>
          </div>
        </dl>
      </div>

      <div class="hero-art" aria-hidden="true">
        <div class="moon"></div>
        <div class="snow snow-one"></div>
        <div class="snow snow-two"></div>
        <div class="snow snow-three"></div>
        <div class="tree">
          <div class="tree-star">✦</div>
          <div class="tree-layer tree-layer-one"></div>
          <div class="tree-layer tree-layer-two"></div>
          <div class="tree-layer tree-layer-three"></div>
          <div class="ornament ornament-one"></div>
          <div class="ornament ornament-two"></div>
          <div class="ornament ornament-three"></div>
          <div class="ornament ornament-four"></div>
          <div class="tree-trunk"></div>
        </div>
        <div class="snowfield"></div>
        <div class="gift gift-one"></div>
        <div class="gift gift-two"></div>
      </div>
    </section>

    <section id="plan" class="content-section">
      <div class="section-heading">
        <p class="eyebrow">DELIVERY BASELINE</p>
        <h2>先把产品规则做对，再把体验做美。</h2>
        <p>
          仓库已按模块化单体完成初始化。第一阶段的每一步都以可运行闭环、权限边界和自动化验证为完成标准。
        </p>
      </div>

      <div class="capability-grid">
        <article class="capability-card">
          <span class="card-index">01</span>
          <h3>体验与技术同构</h3>
          <p>树体、背景与动态装饰分层渲染，逻辑槽位不依赖屏幕像素，支持后续增密与换主题。</p>
        </article>
        <article class="capability-card">
          <span class="card-index">02</span>
          <h3>隐私由服务端保证</h3>
          <p>解锁前使用独立响应 DTO；公开分享链接无法换取管理权限，不依赖前端隐藏内容。</p>
        </article>
        <article class="capability-card">
          <span class="card-index">03</span>
          <h3>可扩展但不过度拆分</h3>
          <p>模板注册表预留节日扩展能力，核心业务保持在一个可事务化的模块化单体中。</p>
        </article>
      </div>
    </section>

    <section id="status" class="status-panel">
      <div>
        <p class="eyebrow">FOUNDATION STATUS</p>
        <h2>工程地基已经点亮</h2>
        <p>当前是初始化版本，核心业务将沿“垂直闭环 → 视觉主题 → 分享运营 → 生产加固”推进。</p>
      </div>
      <div class="status-stack">
        <div class="status-row">
          <span>Frontend</span>
          <strong class="state-ready">Ready · Vue 3</strong>
        </div>
        <div class="status-row">
          <span>Backend</span>
          <strong
            :class="{
              'state-ready': apiStatus === 'online',
              'state-offline': apiStatus === 'offline',
            }"
          >
            <template v-if="apiStatus === 'checking'">Checking · Spring Boot</template>
            <template v-else-if="apiStatus === 'online'">
              Online · v{{ platform?.version }}
            </template>
            <template v-else>Offline · start backend</template>
          </strong>
        </div>
        <div class="status-row">
          <span>Database</span>
          <strong>Baseline · MySQL + Flyway</strong>
        </div>
        <p v-if="platform" class="server-time">
          服务端时间 · {{ formatShanghaiDate(platform.serverTime) }}
        </p>
      </div>
    </section>

    <footer>
      <span>Christmas Wish · 2026</span>
      <span>把期待做成一份可以打开的礼物。</span>
    </footer>
  </main>
</template>
