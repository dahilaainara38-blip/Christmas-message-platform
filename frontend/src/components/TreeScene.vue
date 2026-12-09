<script setup lang="ts">
import { computed } from 'vue'
import treeImage from '../assets/tree-concept.png'
import type { Decoration } from '../lib/types'

const props = withDefaults(
  defineProps<{
    title: string
    decorations?: Decoration[]
    messageCount?: number
    locked?: boolean
    compact?: boolean
  }>(),
  {
    decorations: () => [],
    messageCount: 0,
    locked: true,
    compact: false,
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
</script>

<template>
  <figure
    class="tree-scene"
    :class="{ 'tree-scene--compact': compact }"
    data-slot="tree-preview"
    data-alt="A softly lit Christmas tree with warm ornaments"
    data-kind="product"
    :aria-label="`${title}的圣诞树预览`"
  >
    <img
      :src="treeImage"
      width="260"
      height="400"
      :alt="`${title}的圣诞树`"
      :loading="compact ? 'lazy' : 'eager'"
    />
    <span
      v-for="(decoration, index) in displayedDecorations"
      :key="decoration.slot"
      class="tree-ornament"
      :class="[
        `tree-ornament--${decoration.kind}`,
        `tree-ornament--${decoration.variant}`,
      ]"
      :style="decorationStyle(index)"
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
