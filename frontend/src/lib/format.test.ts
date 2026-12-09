import { describe, expect, it } from 'vitest'
import { formatShanghaiDate } from './format'

describe('formatShanghaiDate', () => {
  it('formats server dates in Asia/Shanghai', () => {
    expect(formatShanghaiDate('2026-12-24T16:00:00Z')).toContain('12月25日')
  })

  it('uses a readable fallback for invalid values', () => {
    expect(formatShanghaiDate('not-a-date')).toBe('时间待同步')
  })
})
