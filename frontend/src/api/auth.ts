import http, { getErrorMessage } from './http'
import { saveLoginInfo, type LoginInfo } from './session'

interface ApiResponse<T> {
  code: number
  message: string
  data: T
}

interface LoginData {
  userId: string | number
  accessToken: string
  role?: string
}

const MOBILE_PATTERN = /^1[3-9]\d{9}$/

export function isValidMobile(mobile: string) {
  return MOBILE_PATTERN.test(mobile)
}

async function login(loginType: string, params: Record<string, string>) {
  try {
    const response = await http.post<ApiResponse<LoginData>>('/api/v1/auth/portal/login', {
      loginType,
      params
    })
    const data = response.data.data
    if (!data?.userId || !data.accessToken) throw new Error('登录响应缺少用户或 Token')
    const info: LoginInfo = {
      userId: String(data.userId),
      accessToken: data.accessToken,
      role: data.role || 'USER'
    }
    saveLoginInfo(info)
    return info
  } catch (error) {
    throw new Error(getErrorMessage(error, '登录失败'))
  }
}

export function loginByPhonePassword(phone: string, password: string) {
  return login('MOBILE_PWD', { phone_number: phone, password })
}

export function loginByEmailPassword(email: string, password: string) {
  return login('EMAIL_PWD', { email, password })
}

export function loginBySms(phone: string, code: string) {
  return login('smsLogin', { phone_number: phone, sms: code })
}

export async function sendSmsCode(phone: string) {
  try {
    await http.post('/api/v1/auth/portal/sendcode', { phone })
  } catch (error) {
    throw new Error(getErrorMessage(error, '验证码发送失败'))
  }
}

export async function logoutPortal() {
  try {
    await http.delete('/api/v1/auth/portal/logout')
  } catch {
    // Local state is authoritative for this stateless JWT client.
  }
}
