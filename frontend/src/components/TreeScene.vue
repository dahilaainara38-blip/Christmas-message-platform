<script setup lang="ts">
import { computed } from 'vue'
import { DEFAULT_THEME_CONFIG, selectionFromTheme } from '../lib/theme'
import type { Decoration, ThemeConfig } from '../lib/types'
import { christmasTreeManifest } from '../themes/christmas-tree/manifest'

const props = withDefaults(
  defineProps<{
    title: string
    decorations?: Decoration[]
    messageCount?: number
    locked?: boolean
    compact?: boolean
    theme?: ThemeConfig | null
    ceremony?: 'still' | 'inviting' | 'opening'
  }>(),
  {
    decorations: () => [],
    messageCount: 0,
    locked: true,
    compact: false,
    theme: () => DEFAULT_THEME_CONFIG,
    ceremony: 'still',
  },
)

const bands = [
  { y: 17, count: 2, spread: 8 },
  { y: 26, count: 4, spread: 14 },
  { y: 36, count: 5, spread: 20 },
  { y: 47, count: 6, spread: 25 },
  { y: 59, count: 7, spread: 30 },
  { y: 72, count: 7, spread: 34 },
  { y: 84, count: 6, spread: 33 },
]

const positions = computed(() => {
  const result: Array<{ x: number; y: number }> = []
  bands.forEach((band) => {
    for (let index = 0; index < band.count; index++) {
      const offset = band.count === 1 ? 0 : index / (band.count - 1) - 0.5
      result.push({
        x: 50 + offset * band.spread * 2,
        y: band.y + (index % 2 === 0 ? 0 : 2),
      })
    }
  })
  return result
})

function decorationStyle(index: number) {
  const position = positions.value[index % positions.value.length]
  return {
    '--tree-x': `${position?.x ?? 50}%`,
    '--tree-y': `${position?.y ?? 50}%`,
  }
}

const displayedDecorations = computed(() => props.decorations.slice(0, 36))
const theme = computed(() => selectionFromTheme(props.theme))
const imageLayers = christmasTreeManifest.layers.filter((layer) => layer.type === 'image')
const slotLayer = christmasTreeManifest.layers.find(
  (layer) => layer.type === 'slots',
)
const topperLayer = christmasTreeManifest.layers.find(
  (layer) => layer.type === 'topper',
)
</script>

<template>
  <figure
    class="tree-scene"
    :class="[
      {
        'tree-scene--compact': compact,
      },
      `tree-scene--background-${theme.background}`,
      `tree-scene--palette-${theme.palette}`,
      `tree-scene--ceremony-${ceremony}`,
    ]"
    data-slot="tree-preview"
    data-alt="A softly lit Christmas tree with warm ornaments"
    data-kind="product"
    :aria-label="`${title}的圣诞树预览`"
  >
    <template v-for="layer in imageLayers" :key="layer.id">
      <picture
        v-for="image in layer.images"
        :key="image.id"
        class="tree-layer"
        :class="[
          `tree-layer--${layer.id}`,
          `tree-layer--${image.id}`,
          image.animation ? `tree-layer--motion-${image.animation}` : '',
        ]"
        :style="{ zIndex: layer.zIndex }"
      >
        <source v-if="image.avif" :srcset="image.avif" type="image/avif" />
        <source v-if="image.webp" :srcset="image.webp" type="image/webp" />
        <img
          :src="image.src"
          width="520"
          height="800"
          :alt="layer.id === 'scene' ? `${title}的圣诞树` : ''"
          :aria-hidden="layer.id !== 'scene'"
          :loading="compact ? 'lazy' : 'eager'"
          draggable="false"
        />
      </picture>
    </template>
    <span
      class="tree-scene__topper"
      :style="{ zIndex: topperLayer?.zIndex }"
      data-keep
      aria-hidden="true"
    >
      <svg v-if="theme.topper === 'star'" viewBox="0 0 64 64">
        <path
          d="M32 5l7.6 17.1 18.6 1.7-14.1 12.3 4.2 18.2L32 45l-16.3 9.3 4.2-18.2L5.8 23.8l18.6-1.7z"
        />
      </svg>
      <svg v-else-if="theme.topper === 'snowflake'" viewBox="0 0 64 64">
        <g fill="none" stroke="currentColor" stroke-linecap="round" stroke-width="3">
          <path d="M32 7v50M10.3 19.5l43.4 25M10.3 44.5l43.4-25" />
          <path d="M25 12l7 6 7-6M25 52l7-6 7 6M13 27l9 1-3-8M51 37l-9-1 3 8M13 37l9-1-3 8M51 27l-9 1 3-8" />
        </g>
      </svg>
      <svg v-else viewBox="0 0 64 64">
        <g fill="none" stroke="currentColor" stroke-linecap="round" stroke-linejoin="round" stroke-width="3">
          <path d="M28 25C18 15 8 18 9 27c1 8 10 9 16 4l7-6M36 25c10-10 20-7 19 2-1 8-10 9-16 4l-7-6" />
          <path d="M32 30l-9 23 9-7 9 7-9-23z" />
        </g>
      </svg>
    </span>
    <span
      v-for="(decoration, index) in displayedDecorations"
      :key="decoration.slot"
      class="tree-ornament"
      :class="[
        `tree-ornament--${decoration.kind}`,
        `tree-ornament--${decoration.variant}`,
      ]"
      :style="{ ...decorationStyle(index), zIndex: slotLayer?.zIndex }"
      data-keep
      role="img"
      :aria-label="locked ? '一份尚未开启的祝福' : '一份祝福'"
    ></span>

    <div class="tree-scene__caption" data-keep>
      <p>
        <strong>{{ messageCount }}</strong>
        份祝福
      </p>
      <p>{{ locked ? '等待圣诞节开启' : '祝福已经可以阅读' }}</p>
    </div>
  </figure>
</template>
