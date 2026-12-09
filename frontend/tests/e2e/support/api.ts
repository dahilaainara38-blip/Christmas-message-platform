import { expect, type APIRequestContext } from '@playwright/test'

const baseUrl = process.env.E2E_FRONTEND_URL ?? 'http://127.0.0.1:5173'

interface CsrfToken {
  headerName: string
  token: string
}

export interface E2eWall {
  id: string
  shareCode: string
  title: string
  unlockAt: string
}

async function csrf(api: APIRequestContext): Promise<CsrfToken> {
  const response = await api.get(`${baseUrl}/api/v1/auth/csrf`)
  expect(response.ok()).toBeTruthy()
  return (await response.json()) as CsrfToken
}

async function write<T>(
  api: APIRequestContext,
  method: 'POST' | 'PUT' | 'DELETE',
  path: string,
  data?: unknown,
): Promise<T> {
  const token = await csrf(api)
  const response = await api.fetch(`${baseUrl}${path}`, {
    method,
    headers: {
      Accept: 'application/json',
      [token.headerName]: token.token,
    },
    data,
  })
  if (!response.ok()) {
    throw new Error(
      `${method} ${path} failed with ${response.status()}: ${await response.text()}`,
    )
  }
  if (response.status() === 204) return undefined as T
  return (await response.json()) as T
}

export async function read<T>(api: APIRequestContext, path: string): Promise<T> {
  const response = await api.get(`${baseUrl}${path}`)
  if (!response.ok()) {
    throw new Error(`GET ${path} failed with ${response.status()}: ${await response.text()}`)
  }
  return (await response.json()) as T
}

export async function registerAndLogin(
  api: APIRequestContext,
  label: string,
): Promise<{ email: string; password: string }> {
  const suffix = `${Date.now()}-${Math.random().toString(36).slice(2, 8)}`
  const email = `${label}-${suffix}@example.com`
  const password = 'E2eWish2026'
  await write(api, 'POST', '/api/v1/auth/register', {
    email,
    password,
    nickname: `E2E ${label}`,
  })
  await write(api, 'POST', '/api/v1/auth/login', { email, password })
  return { email, password }
}

export async function createPublishedWall(
  api: APIRequestContext,
  unlockInMs: number,
): Promise<E2eWall> {
  const title = `E2E 圣诞树 ${Date.now()}`
  const wall = await write<E2eWall>(api, 'POST', '/api/v1/walls', {
    title,
    recipientName: '测试收礼人',
    intro: '这是一棵端到端测试树。',
    unlockAt: new Date(Date.now() + unlockInMs).toISOString(),
  })
  await write(api, 'PUT', `/api/v1/walls/${wall.id}/theme`, {
    background: 'forest-dawn',
    palette: 'champagne-gold',
    topper: 'snowflake',
  })
  return write<E2eWall>(api, 'POST', `/api/v1/walls/${wall.id}/publish`)
}

export async function submitMessage(
  api: APIRequestContext,
  shareCode: string,
  content: string,
  senderName?: string,
) {
  return write(api, 'POST', `/api/v1/public/walls/${shareCode}/messages`, {
    content,
    senderName: senderName ?? null,
    displayMode: senderName ? 'NAMED' : 'ANONYMOUS',
  })
}
