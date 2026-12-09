import { computed, readonly, ref } from 'vue'
import { api, isUnauthorized } from '../lib/api'
import type { User } from '../lib/types'

const user = ref<User | null>(null)
const loading = ref(false)
const hydrated = ref(false)
let restorePromise: Promise<User | null> | null = null

async function restore(): Promise<User | null> {
  if (hydrated.value) {
    return user.value
  }
  if (restorePromise) {
    return restorePromise
  }

  restorePromise = (async () => {
    loading.value = true
    try {
      user.value = await api.me()
    } catch (error) {
      if (!isUnauthorized(error)) {
        throw error
      }
      user.value = null
    } finally {
      hydrated.value = true
      loading.value = false
      restorePromise = null
    }
    return user.value
  })()

  return restorePromise
}

async function login(email: string, password: string, captchaToken?: string): Promise<User> {
  const currentUser = await api.login({ email, password }, captchaToken)
  user.value = currentUser
  hydrated.value = true
  return currentUser
}

async function register(email: string, password: string, nickname: string): Promise<User> {
  return api.register({ email, password, nickname })
}

async function logout(): Promise<void> {
  await api.logout()
  user.value = null
  hydrated.value = true
}

export function useAuth() {
  return {
    user: readonly(user),
    loading: readonly(loading),
    isAuthenticated: computed(() => user.value !== null),
    restore,
    login,
    register,
    logout,
  }
}
