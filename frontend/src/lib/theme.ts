import type {
  ThemeBackground,
  ThemeConfig,
  ThemeOptions,
  ThemePalette,
  ThemeSelection,
  ThemeTopper,
} from './types'

export const DEFAULT_THEME_CONFIG: ThemeConfig = {
  schemaVersion: 1,
  templateKey: 'christmas-tree',
  templateVersion: 1,
  background: 'snow-night',
  palette: 'winter-wonderland',
  topper: 'star',
  decorationKinds: ['bauble', 'bell', 'gift', 'letter'],
}

export const DEFAULT_THEME_OPTIONS: ThemeOptions = {
  backgrounds: ['snow-night', 'forest-dawn'],
  palettes: ['winter-wonderland', 'champagne-gold', 'snow-silver'],
  toppers: ['star', 'snowflake', 'ribbon'],
}

export function selectionFromTheme(config?: Partial<ThemeConfig> | null): ThemeSelection {
  return {
    background: config?.background ?? DEFAULT_THEME_CONFIG.background,
    palette: config?.palette ?? DEFAULT_THEME_CONFIG.palette,
    topper: config?.topper ?? DEFAULT_THEME_CONFIG.topper,
  }
}

export function configFromSelection(selection: ThemeSelection): ThemeConfig {
  return {
    ...DEFAULT_THEME_CONFIG,
    ...selection,
  }
}

export function sameSelection(left: ThemeSelection, right: ThemeSelection): boolean {
  return (
    left.background === right.background &&
    left.palette === right.palette &&
    left.topper === right.topper
  )
}

export const themeOptionMeta: Record<
  'backgrounds' | 'palettes' | 'toppers',
  Array<{
    value: ThemeBackground | ThemePalette | ThemeTopper
    label: string
    description: string
  }>
> = {
  backgrounds: [
    {
      value: 'snow-night',
      label: '雪夜深蓝',
      description: '更深的雪幕，让暖色灯光成为主角。',
    },
    {
      value: 'forest-dawn',
      label: '森林晨雾',
      description: '雾松灰与柔和晨光，安静而轻盈。',
    },
  ],
  palettes: [
    {
      value: 'winter-wonderland',
      label: '冬夜暖金',
      description: '琥珀、松绿与奶油白的经典圣诞配色。',
    },
    {
      value: 'champagne-gold',
      label: '香槟金',
      description: '克制的金色光晕，适合更正式的礼物。',
    },
    {
      value: 'snow-silver',
      label: '雾银',
      description: '冷银与雾蓝的交界，清透而安静。',
    },
  ],
  toppers: [
    {
      value: 'star',
      label: '星芒',
      description: '树顶亮起一枚暖色五角星。',
    },
    {
      value: 'snowflake',
      label: '雪花',
      description: '用一枚六角雪花标记初雪的夜晚。',
    },
    {
      value: 'ribbon',
      label: '缎带',
      description: '像刚刚系好的礼物，保留拆封前的期待。',
    },
  ],
}
