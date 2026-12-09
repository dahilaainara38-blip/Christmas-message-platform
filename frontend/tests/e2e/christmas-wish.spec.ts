import { expect, test, type Page } from '@playwright/test'
import {
  createPublishedWall,
  read,
  registerAndLogin,
  submitMessage,
} from './support/api'

async function expectNoHorizontalOverflow(page: Page) {
  const width = await page.evaluate(() => ({
    viewport: document.documentElement.clientWidth,
    content: document.documentElement.scrollWidth,
  }))
  expect(width.content).toBe(width.viewport)
}

test('new owner creates and shares a themed tree, then an anonymous friend leaves a blessing', async ({
  page,
}, testInfo) => {
  const suffix = `${Date.now()}-${Math.random().toString(36).slice(2, 8)}`
  const email = `browser-${suffix}@example.com`
  const password = 'E2eWish2026'

  await page.goto('/register')
  await page.locator('#register-nickname').fill('端到端树主人')
  await page.locator('#register-email').fill(email)
  await page.locator('#register-password').fill(password)
  await page.locator('#register-confirm').fill(password)
  await page.locator('.form-panel form button[type="submit"]').click()

  await expect(page).toHaveURL(/\/login\?registered=1$/)
  await expect(page.getByText('账户已经创建，请使用刚才的邮箱登录。')).toBeVisible()
  await page.locator('#login-email').fill(email)
  await page.locator('#login-password').fill(password)
  await page.locator('.form-panel form button[type="submit"]').click()
  await expect(page).toHaveURL(/\/dashboard$/)

  await page.goto('/create')
  await expect(page.locator('.theme-picker fieldset:not([disabled])')).toHaveCount(3)
  await page.locator('#wall-title').fill('给冬天的一棵树')
  await page.locator('#recipient-name').fill('小满')
  await page.locator('#wall-intro').fill('请把今年没来得及说的话，留在这里。')
  await page.locator('.theme-option', { hasText: '森林晨雾' }).click()
  await page.locator('.theme-option', { hasText: '香槟金' }).click()
  await page.locator('.theme-option', { hasText: '雪花' }).click()
  await page.locator('.form-panel form button[type="submit"]').click()

  await expect(page).toHaveURL(/\/wall\/[^/]+$/)
  await expect(page.getByRole('heading', { name: '给冬天的一棵树' })).toBeVisible()
  await expect(page.locator('.manage-grid .tree-scene')).toHaveClass(
    /tree-scene--background-forest-dawn/,
  )

  const shareUrl = await page.locator('#share-link').inputValue()
  const shareCode = new URL(shareUrl).pathname.split('/').at(-1)
  expect(shareCode).toBeTruthy()

  await page.getByRole('button', { name: '分享和保存' }).click()
  await expect(page.getByRole('heading', { name: '分享这棵圣诞树' })).toBeVisible()
  await page.waitForFunction(() => {
    const image = document.querySelector<HTMLImageElement>(
      '.share-preview img[alt*="分享海报"]',
    )
    return Boolean(image && image.complete && image.naturalWidth > 0)
  })
  await page.locator('.dialog-close-row button').click()

  await page.goto(`/tree/${shareCode}`)
  await expect(page.getByRole('heading', { name: '给冬天的一棵树' })).toBeVisible()
  await expect(page.locator('.tree-scene')).toHaveClass(/tree-scene--palette-champagne-gold/)
  await page.getByRole('button', { name: '留下一份祝福' }).click()
  const blessing = `E2E anonymous blessing ${suffix}`
  await page.locator('#message-content').fill(blessing)
  await page.locator('.message-dialog form:not(.dialog-close-row) button[type="submit"]').click()
  await expect(page.getByText(/祝福已经挂上树，现在是第 1 份/)).toBeVisible()
  await expect(page.getByText(blessing)).toHaveCount(0)
  await expect(page.locator('.public-tree-copy__count strong')).toHaveText('1')

  await page.screenshot({
    path: testInfo.outputPath('public-tree-desktop.png'),
    fullPage: true,
  })
  await page.setViewportSize({ width: 375, height: 812 })
  await page.reload()
  await expect(page.locator('.public-tree-hero .tree-scene')).toBeVisible()
  await expectNoHorizontalOverflow(page)
  await page.screenshot({
    path: testInfo.outputPath('public-tree-mobile.png'),
    fullPage: true,
  })
})

test('owner manages theme, waits for unlock, reads every blessing and deletes one', async ({
  page,
}, testInfo) => {
  const api = page.context().request
  await registerAndLogin(api, 'unlock-owner')
  const wall = await createPublishedWall(api, 10_000)
  const firstBlessing = `E2E first blessing ${Date.now()}`
  const secondBlessing = `E2E second blessing ${Date.now()}`
  await submitMessage(api, wall.shareCode, firstBlessing)
  await submitMessage(api, wall.shareCode, secondBlessing, '阿遥')

  await page.goto(`/wall/${wall.id}`)
  await expect(page.getByRole('heading', { name: wall.title })).toBeVisible()
  await expect(page.getByText('礼物还没有拆开')).toBeVisible()
  await expect(page.getByRole('link', { name: '开启祝福' })).toHaveCount(0)

  await page.getByRole('link', { name: '编辑主题' }).click()
  await expect(page.getByRole('heading', { name: '给这棵树换一种夜色' })).toBeVisible()
  await expect(page.locator('.theme-option--selected strong')).toHaveText([
    '森林晨雾',
    '香槟金',
    '雪花',
  ])
  await page.locator('.theme-option', { hasText: '雾银' }).click()
  await page.locator('.theme-option', { hasText: '缎带' }).click()
  await page.getByRole('button', { name: '保存主题' }).click()
  await expect(page.getByText('主题已经保存，新的场景会立即出现在公开树上。')).toBeVisible()

  const waitForUnlock = new Date(wall.unlockAt).getTime() - Date.now() + 500
  if (waitForUnlock > 0) {
    await page.waitForTimeout(waitForUnlock)
  }

  await page.goto(`/wall/${wall.id}/gift`)
  await expect(page.getByText('一份礼物，等你亲手打开')).toBeVisible()
  await expect(page.locator('.tree-scene')).toHaveClass(/tree-scene--palette-snow-silver/)
  await page.screenshot({
    path: testInfo.outputPath('unlock-sealed.png'),
    fullPage: true,
  })

  await page.getByRole('button', { name: '开启我的圣诞礼物' }).click()
  await expect(page.getByText('正在点亮树上的祝福')).toBeVisible()
  await expect(page.getByText(firstBlessing)).toBeVisible()
  await page.getByRole('button', { name: '下一封' }).click()
  await expect(page.getByText(secondBlessing)).toBeVisible()
  await page.getByRole('button', { name: '读完这份礼物' }).click()
  await expect(page.getByText('这份礼物，你已经全部读完了')).toBeVisible()

  await page.reload()
  await expect(page.getByText('这份礼物，你已经全部读完了')).toBeVisible()
  await page.getByRole('button', { name: '再次回顾' }).click()
  await expect(page.getByText(firstBlessing)).toBeVisible()
  await page.getByRole('button', { name: '删除留言' }).click()
  await page.getByRole('button', { name: '确认删除' }).click()
  await expect(page.locator('.reader-progress')).toHaveText('1 / 1')

  const publicWall = await read<{
    messageCount: number
    decorations: unknown[]
  }>(api, `/api/v1/public/walls/${wall.shareCode}`)
  expect(publicWall.messageCount).toBe(1)
  expect(publicWall.decorations).toHaveLength(1)

  const ownerMessages = await read<Array<{ openedAt?: string }>>(
    api,
    `/api/v1/walls/${wall.id}/messages`,
  )
  expect(ownerMessages).toHaveLength(1)
  expect(ownerMessages[0].openedAt).toBeTruthy()

  await page.setViewportSize({ width: 375, height: 812 })
  await page.goto(`/wall/${wall.id}/gift`)
  await expect(page.getByText('这份礼物，你已经全部读完了')).toBeVisible()
  await expectNoHorizontalOverflow(page)
  await page.screenshot({
    path: testInfo.outputPath('unlock-complete-mobile.png'),
    fullPage: true,
  })
})
