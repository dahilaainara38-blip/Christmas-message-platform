<script setup lang="ts">
import { themeOptionMeta } from '../lib/theme'
import type { ThemeOptions, ThemeSelection } from '../lib/types'

type ThemeField = keyof ThemeSelection

const props = defineProps<{
  modelValue: ThemeSelection
  options: ThemeOptions
  disabled?: boolean
}>()

const emit = defineEmits<{
  'update:modelValue': [value: ThemeSelection]
}>()

const groups: Array<{
  field: ThemeField
  optionKey: keyof ThemeOptions
  legend: string
}> = [
  { field: 'background', optionKey: 'backgrounds', legend: '场景光线' },
  { field: 'palette', optionKey: 'palettes', legend: '配色气质' },
  { field: 'topper', optionKey: 'toppers', legend: '树顶装饰' },
]

function select(field: ThemeField, value: string) {
  if (props.disabled) return
  emit('update:modelValue', {
    ...props.modelValue,
    [field]: value,
  })
}
</script>

<template>
  <div class="theme-picker">
    <fieldset
      v-for="group in groups"
      :key="group.field"
      class="theme-picker__group"
      :disabled="disabled"
    >
      <legend>{{ group.legend }}</legend>
      <div class="theme-option-grid">
        <label
          v-for="option in themeOptionMeta[group.optionKey].filter((item) =>
            options[group.optionKey].includes(item.value as never),
          )"
          :key="option.value"
          class="theme-option"
          :class="{ 'theme-option--selected': modelValue[group.field] === option.value }"
        >
          <input
            type="radio"
            :name="group.field"
            :value="option.value"
            :checked="modelValue[group.field] === option.value"
            @change="select(group.field, option.value)"
          />
          <span
            class="theme-option__swatch"
            :class="`theme-option__swatch--${group.field}-${option.value}`"
            aria-hidden="true"
          ></span>
          <span>
            <strong>{{ option.label }}</strong>
            <small>{{ option.description }}</small>
          </span>
        </label>
      </div>
    </fieldset>
  </div>
</template>
