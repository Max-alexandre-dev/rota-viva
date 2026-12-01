const TOKEN_KEY = 'rota-viva.access-token'
const EXPIRES_KEY = 'rota-viva.access-token.expires-at'

function storage(): Storage | null {
  try {
    return typeof sessionStorage === 'undefined' ? null : sessionStorage
  } catch {
    return null
  }
}

export const tokenStorage = {
  get(): string | null {
    const store = storage()
    const token = store?.getItem(TOKEN_KEY)
    if (!token) return null
    const expiresAt = Date.parse(store?.getItem(EXPIRES_KEY) ?? '')
    if (Number.isFinite(expiresAt) && expiresAt <= Date.now()) {
      tokenStorage.clear()
      return null
    }
    return token
  },
  set(token: string, expiresAt?: string) {
    const store = storage()
    store?.setItem(TOKEN_KEY, token)
    if (expiresAt) store?.setItem(EXPIRES_KEY, expiresAt)
    else store?.removeItem(EXPIRES_KEY)
  },
  clear() {
    const store = storage()
    store?.removeItem(TOKEN_KEY)
    store?.removeItem(EXPIRES_KEY)
  },
}
