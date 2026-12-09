import type {
  AdminReport,
  CaptchaChallenge,
  CaptchaVerification,
  MessageDraft,
  PlatformStatus,
  PrivateMessage,
  PublicWall,
  QuarantinedMessage,
  SubmitResult,
  ThemeSelection,
  ThemeTemplate,
  User,
  WallDetail,
  WallDraft,
  WallSummary,
  WallTheme,
} from './types'

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL ?? '/api/v1'

export class ApiError extends Error {
  readonly status: number
  readonly code: string
  readonly details: Record<string, string>

  constructor(
    status: number,
    code: string,
    message: string,
    details: Record<string, string> = {},
  ) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.code = code
    this.details = details
  }
}

let csrfToken: string | null = null
let csrfHeader = 'X-XSRF-TOKEN'

async function ensureCsrf(force = false): Promise<string> {
  if (csrfToken && !force) {
    return csrfToken
  }

  const response = await fetch(`${API_BASE_URL}/auth/csrf`, {
    credentials: 'same-origin',
    headers: { Accept: 'application/json' },
  })
  if (!response.ok) {
    throw new ApiError(response.status, 'CSRF_UNAVAILABLE', '安全校验暂时不可用，请刷新页面。')
  }
  const payload = (await response.json()) as { headerName: string; token: string }
  csrfToken = payload.token
  csrfHeader = payload.headerName
  return payload.token
}

interface RequestOptions {
  method?: 'GET' | 'POST' | 'PUT' | 'DELETE'
  body?: unknown
  headers?: Record<string, string>
}

async function request<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const method = options.method ?? 'GET'
  const headers: Record<string, string> = {
    Accept: 'application/json',
    ...options.headers,
  }
  if (options.body !== undefined) {
    headers['Content-Type'] = 'application/json'
  }
  if (method !== 'GET') {
    headers[csrfHeader] = await ensureCsrf()
  }

  const response = await fetch(`${API_BASE_URL}${path}`, {
    method,
    credentials: 'same-origin',
    headers,
    body: options.body === undefined ? undefined : JSON.stringify(options.body),
  })

  if (!response.ok) {
    let payload: {
      code?: string
      message?: string
      details?: Record<string, string>
    } = {}
    try {
      payload = await response.json()
    } catch {
      // Keep a useful generic error when the server returns no JSON body.
    }
    throw new ApiError(
      response.status,
      payload.code ?? 'REQUEST_FAILED',
      payload.message ?? '请求没有成功，请稍后重试。',
      payload.details,
    )
  }

  if (response.status === 204) {
    return undefined as T
  }
  return response.json() as Promise<T>
}

export const api = {
  status: async (signal?: AbortSignal) => {
    const response = await fetch(`${API_BASE_URL}/public/status`, {
      credentials: 'same-origin',
      headers: { Accept: 'application/json' },
      signal,
    })
    if (!response.ok) {
      throw new ApiError(response.status, 'STATUS_UNAVAILABLE', '服务状态暂时不可用。')
    }
    return response.json() as Promise<PlatformStatus>
  },
  register: (input: { email: string; password: string; nickname: string }) =>
    request<User>('/auth/register', { method: 'POST', body: input }),
  login: async (input: { email: string; password: string }, captchaToken?: string) => {
    const user = await request<User>('/auth/login', {
      method: 'POST',
      body: input,
      headers: captchaToken ? { 'X-Captcha-Token': captchaToken } : undefined,
    })
    await ensureCsrf(true)
    return user
  },
  logout: async () => {
    await request<{ loggedOut: boolean }>('/auth/logout', { method: 'POST' })
    csrfToken = null
  },
  me: () => request<User>('/users/me'),
  myWalls: () => request<WallSummary[]>('/walls/my'),
  wall: (wallId: string) => request<WallDetail>(`/walls/${encodeURIComponent(wallId)}`),
  createWall: (input: WallDraft) =>
    request<WallDetail>('/walls', { method: 'POST', body: input }),
  publishWall: (wallId: string) =>
    request<WallDetail>(`/walls/${encodeURIComponent(wallId)}/publish`, { method: 'POST' }),
  setAccepting: (wallId: string, accepting: boolean) =>
    request<WallDetail>(`/walls/${encodeURIComponent(wallId)}/accepting-messages`, {
      method: 'PUT',
      body: { accepting },
    }),
  publicWall: (shareCode: string) =>
    request<PublicWall>(`/public/walls/${encodeURIComponent(shareCode)}`),
  themeTemplate: () => request<ThemeTemplate>('/public/themes/christmas-tree'),
  wallTheme: (wallId: string) =>
    request<WallTheme>(`/walls/${encodeURIComponent(wallId)}/theme`),
  updateWallTheme: (wallId: string, input: ThemeSelection) =>
    request<WallTheme>(`/walls/${encodeURIComponent(wallId)}/theme`, {
      method: 'PUT',
      body: input,
    }),
  submitMessage: (shareCode: string, input: MessageDraft, captchaToken?: string) =>
    request<SubmitResult>(`/public/walls/${encodeURIComponent(shareCode)}/messages`, {
      method: 'POST',
      headers: captchaToken ? { 'X-Captcha-Token': captchaToken } : undefined,
      body: {
        content: input.content,
        senderName: input.displayMode === 'NAMED' ? input.senderName : null,
        displayMode: input.displayMode,
      },
    }),
  ownerMessages: (wallId: string) =>
    request<PrivateMessage[]>(`/walls/${encodeURIComponent(wallId)}/messages`),
  openMessage: (wallId: string, messageId: string) =>
    request<PrivateMessage>(
      `/walls/${encodeURIComponent(wallId)}/messages/${encodeURIComponent(messageId)}/open`,
      { method: 'POST' },
    ),
  deleteMessage: (wallId: string, messageId: string) =>
    request<void>(
      `/walls/${encodeURIComponent(wallId)}/messages/${encodeURIComponent(messageId)}`,
      { method: 'DELETE' },
    ),
  quarantineQueue: () =>
    request<QuarantinedMessage[]>('/admin/messages/quarantine'),
  hiddenMessages: () =>
    request<QuarantinedMessage[]>('/admin/messages/hidden'),
  approveMessage: (messageId: string, reason: string) =>
    request<QuarantinedMessage>(
      `/admin/messages/${encodeURIComponent(messageId)}/approve`,
      { method: 'POST', body: { reason } },
    ),
  rejectMessage: (messageId: string, reason: string) =>
    request<QuarantinedMessage>(
      `/admin/messages/${encodeURIComponent(messageId)}/reject`,
      { method: 'POST', body: { reason } },
    ),
  restoreMessage: (messageId: string, reason: string) =>
    request<QuarantinedMessage>(
      `/admin/messages/${encodeURIComponent(messageId)}/restore`,
      { method: 'POST', body: { reason } },
    ),
  openReports: () => request<AdminReport[]>('/admin/reports'),
  resolveReport: (reportId: string, action: 'HIDE' | 'DISMISS', reason: string) =>
    request<AdminReport>(`/admin/reports/${encodeURIComponent(reportId)}/resolve`, {
      method: 'POST',
      body: { action, reason },
    }),
  captchaChallenge: () =>
    request<CaptchaChallenge>('/public/captcha/challenge', { method: 'POST' }),
  verifyCaptcha: (challengeId: string, answer: string) =>
    request<CaptchaVerification>('/public/captcha/verify', {
      method: 'POST',
      body: { challengeId, answer },
    }),
  reportMessage: (
    wallId: string,
    messageId: string,
    reasonCode: 'INAPPROPRIATE' | 'SPAM' | 'PRIVACY' | 'OTHER',
    detail: string,
  ) =>
    request<{ reportId: string; status: string }>(
      `/walls/${encodeURIComponent(wallId)}/messages/${encodeURIComponent(messageId)}/reports`,
      { method: 'POST', body: { reasonCode, detail } },
    ),
}

export function isUnauthorized(error: unknown): boolean {
  return error instanceof ApiError && error.status === 401
}
