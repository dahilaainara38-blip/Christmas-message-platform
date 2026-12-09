<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'

const props = defineProps<{ target: string }>()
const now = ref(Date.now())
let timer: number | undefined

const remaining = computed(() => Math.max(0, new Date(props.target).getTime() - now.value))
const finished = computed(() => remaining.value === 0)
const days = computed(() => Math.floor(remaining.value / 86_400_000))
const hours = computed(() => Math.floor((remaining.value % 86_400_000) / 3_600_000))
const minutes = computed(() => Math.floor((remaining.value % 3_600_000) / 60_000))
const seconds = computed(() => Math.floor((remaining.value % 60_000) / 1000))

function pad(value: number) {
  return String(value).padStart(2, '0')
}

onMounted(() => {
  timer = window.setInterval(() => {
    now.value = Date.now()
  }, 1000)
})

onBeforeUnmount(() => {
  if (timer !== undefined) {
    window.clearInterval(timer)
  }
})
</script>

<template>
  <p v-if="finished" class="countdown countdown--finished">祝福已经可以开启。</p>
  <p v-else class="countdown" role="timer" aria-live="off">
    <span>{{ days }}<small>天</small></span>
    <span>{{ pad(hours) }}<small>时</small></span>
    <span>{{ pad(minutes) }}<small>分</small></span>
    <span>{{ pad(seconds) }}<small>秒</small></span>
  </p>
</template>
