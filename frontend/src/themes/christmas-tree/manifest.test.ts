import { describe, expect, it } from 'vitest'
import { christmasTreeManifest } from './manifest'

describe('christmas tree layered manifest', () => {
  it('declares the six ordered render layers once', () => {
    expect(christmasTreeManifest.rendererKey).toBe('christmas-tree-v2')
    expect(christmasTreeManifest.layers.map((layer) => layer.id)).toEqual([
      'background',
      'scene',
      'lighting',
      'ornament-slots',
      'foreground',
      'topper',
    ])

    const zIndexes = christmasTreeManifest.layers.map((layer) => layer.zIndex)
    expect(zIndexes).toEqual([...zIndexes].sort((left, right) => left - right))
    expect(new Set(zIndexes).size).toBe(zIndexes.length)
  })

  it('provides modern sources with PNG or tree fallbacks', () => {
    const images = christmasTreeManifest.layers.flatMap(
      (layer) => layer.images ?? [],
    )

    expect(images.length).toBe(4)
    expect(images.every((image) => Boolean(image.src))).toBe(true)
    expect(images.filter((image) => Boolean(image.avif)).length).toBe(4)
    expect(images.filter((image) => Boolean(image.webp)).length).toBe(4)
    expect(
      images.filter((image) => Boolean(image.animation)).map((image) => image.animation),
    ).toEqual(['light-pulse', 'snow-drift'])
  })
})
