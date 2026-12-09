<script setup lang="ts">
import { onMounted } from 'vue'
import AppShell from '../components/AppShell.vue'
import TreeScene from '../components/TreeScene.vue'
import { useAuth } from '../stores/auth'

const auth = useAuth()

onMounted(async () => {
  try {
    await auth.restore()
  } catch {
    // The landing page does not depend on the session endpoint.
  }
})
</script>

<template>
  <AppShell>
    <section class="home-hero">
      <div class="home-hero__copy">
        <h1>把祝福留给圣诞节</h1>
        <p class="lead">
          种下一棵属于你们的树，让朋友把想说的话悄悄挂上去。
        </p>
        <div class="action-row">
          <RouterLink
            class="button button--primary"
            :to="auth.user.value ? '/create' : '/register'"
          >
            {{ auth.user.value ? '创建一棵圣诞树' : '开始一棵圣诞树' }}
          </RouterLink>
          <RouterLink v-if="!auth.user.value" class="button button--quiet" to="/login">
            已有账户，去登录
          </RouterLink>
          <RouterLink v-else class="button button--quiet" to="/dashboard">
            查看我的树
          </RouterLink>
        </div>
      </div>

      <div class="home-hero__visual">
        <TreeScene
          title="冬夜森林"
          :message-count="0"
          :decorations="[]"
          :locked="true"
        />
      </div>
    </section>

    <section class="home-story section-shell" aria-labelledby="home-story-title">
      <div class="story-heading">
        <h2 id="home-story-title">一棵树，装下一群人的话</h2>
        <p>从分享链接到圣诞夜拆封，每一次参与都有回应。</p>
      </div>

      <ol class="story-steps">
        <li>
          <span class="step-number" aria-hidden="true">1</span>
          <div>
            <h3>给她一棵树</h3>
            <p>写下名字与一句邀请，选好解锁的那一天。</p>
          </div>
        </li>
        <li>
          <span class="step-number" aria-hidden="true">2</span>
          <div>
            <h3>让朋友留下祝福</h3>
            <p>朋友无需注册，匿名或署名，把话挂成树上的光。</p>
          </div>
        </li>
        <li>
          <span class="step-number" aria-hidden="true">3</span>
          <div>
            <h3>等到可以打开的那天</h3>
            <p>在此之前只有数量与装饰，内容一直锁在树里。</p>
          </div>
        </li>
      </ol>
    </section>

    <section class="home-close">
      <div class="home-close__inner">
        <h2>有些话，值得等一等。</h2>
        <RouterLink
          class="button button--primary"
          :to="auth.user.value ? '/create' : '/register'"
        >
          开始创建
        </RouterLink>
      </div>
    </section>
  </AppShell>
</template>
