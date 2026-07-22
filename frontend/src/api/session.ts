export interface LoginInfo {
  userId: string
  accessToken: string
  role: string
}

const STORAGE_KEY = 'xm3qzt_login'

export function saveLoginInfo(info: LoginInfo) {
  window.localStorage.setItem(STORAGE_KEY, JSON.stringify(info))
}

export function readLoginInfo(): LoginInfo | null {
  const value = window.localStorage.getItem(STORAGE_KEY)
  if (!value) return null
  try {
    const parsed = JSON.parse(value) as Partial<LoginInfo>
    return parsed.userId && parsed.accessToken
      ? { userId: parsed.userId, accessToken: parsed.accessToken, role: parsed.role || 'USER' }
      : null
  } catch {
    return null
  }
}

export function clearLoginInfo() {
  window.localStorage.removeItem(STORAGE_KEY)
}

export function isLoggedIn() {
  return Boolean(readLoginInfo())
}
