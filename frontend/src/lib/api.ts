const API_BASE_URL = import.meta.env.VITE_API_BASE_URL ?? '/api/v1'

export interface PlatformStatus {
  name: string
  version: string
  phase: string
  serverTime: string
}

export async function getPlatformStatus(signal?: AbortSignal): Promise<PlatformStatus> {
  const response = await fetch(`${API_BASE_URL}/public/status`, {
    headers: { Accept: 'application/json' },
    signal,
  })

  if (!response.ok) {
    throw new Error(`API returned ${response.status}`)
  }

  return response.json() as Promise<PlatformStatus>
}
