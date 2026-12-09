import { describe, expect, it } from 'vitest'
import {
  configFromSelection,
  DEFAULT_THEME_CONFIG,
  sameSelection,
  selectionFromTheme,
} from './theme'

describe('theme helpers', () => {
  it('falls back to the active template defaults', () => {
    expect(selectionFromTheme(null)).toEqual({
      background: 'snow-night',
      palette: 'winter-wonderland',
      topper: 'star',
    })
  })

  it('preserves template identity when building a preview config', () => {
    const config = configFromSelection({
      background: 'forest-dawn',
      palette: 'champagne-gold',
      topper: 'snowflake',
    })

    expect(config).toEqual({
      ...DEFAULT_THEME_CONFIG,
      background: 'forest-dawn',
      palette: 'champagne-gold',
      topper: 'snowflake',
    })
  })

  it('compares only user-editable theme fields', () => {
    const left = selectionFromTheme({
      background: 'forest-dawn',
      palette: 'snow-silver',
      topper: 'ribbon',
    })
    const right = selectionFromTheme({
      ...DEFAULT_THEME_CONFIG,
      background: 'forest-dawn',
      palette: 'snow-silver',
      topper: 'ribbon',
    })

    expect(sameSelection(left, right)).toBe(true)
  })
})
