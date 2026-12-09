import treeSceneAvif from './layers/tree-body-v2.avif'
import treeScenePng from './layers/tree-body-v2.png'
import treeSceneWebp from './layers/tree-body-v2.webp'
import backdropAvif from './layers/scene-backdrop-v2.avif'
import backdropPng from './layers/scene-backdrop-v2.png'
import backdropWebp from './layers/scene-backdrop-v2.webp'
import lightingAvif from './layers/lighting-bloom-v2-1x.avif'
import lightingPng from './layers/lighting-bloom-v2-1x.png'
import lightingWebp from './layers/lighting-bloom-v2-1x.webp'
import snowfallAvif from './layers/snowfall-v2-1x.avif'
import snowfallPng from './layers/snowfall-v2-1x.png'
import snowfallWebp from './layers/snowfall-v2-1x.webp'

export interface LayerImage {
  id: string
  src: string
  avif?: string
  webp?: string
  animation?: 'light-pulse' | 'snow-drift'
}

export interface RenderLayer {
  id:
    | 'background'
    | 'scene'
    | 'lighting'
    | 'ornament-slots'
    | 'foreground'
    | 'topper'
  type: 'image' | 'slots' | 'topper'
  label: string
  zIndex: number
  images?: LayerImage[]
}

export interface ThemeRenderManifest {
  rendererKey: string
  version: number
  aspectRatio: string
  sceneAspectRatio: string
  layers: RenderLayer[]
}

const manifest = {
  rendererKey: 'christmas-tree-v2',
  version: 2,
  aspectRatio: '13 / 20',
  sceneAspectRatio: '13 / 20',
  layers: [
    {
      id: 'background',
      type: 'image',
      label: '夜空与远景森林',
      zIndex: 0,
      images: [
        {
          id: 'backdrop',
          avif: backdropAvif,
          webp: backdropWebp,
          src: backdropPng,
        },
      ],
    },
    {
      id: 'scene',
      type: 'image',
      label: '圣诞树主体',
      zIndex: 10,
      images: [
        {
          id: 'tree',
          avif: treeSceneAvif,
          webp: treeSceneWebp,
          src: treeScenePng,
        },
      ],
    },
    {
      id: 'lighting',
      type: 'image',
      label: '暖色灯串与光晕',
      zIndex: 20,
      images: [
        {
          id: 'bokeh',
          avif: lightingAvif,
          webp: lightingWebp,
          src: lightingPng,
          animation: 'light-pulse',
        },
      ],
    },
    {
      id: 'ornament-slots',
      type: 'slots',
      label: '祝福装饰层',
      zIndex: 30,
    },
    {
      id: 'foreground',
      type: 'image',
      label: '前景落雪与地面雪光',
      zIndex: 40,
      images: [
        {
          id: 'snowfall',
          avif: snowfallAvif,
          webp: snowfallWebp,
          src: snowfallPng,
          animation: 'snow-drift',
        },
      ],
    },
    {
      id: 'topper',
      type: 'topper',
      label: '主题树顶装饰',
      zIndex: 50,
    },
  ] satisfies RenderLayer[],
} satisfies ThemeRenderManifest

export const christmasTreeManifest: ThemeRenderManifest = manifest
