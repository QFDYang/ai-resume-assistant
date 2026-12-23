import { defineStore } from 'pinia'
import { ref } from 'vue'
import { login as loginApi, register as registerApi, me as meApi } from '@/api/auth'
import type { LoginDto, RegisterDto, UserVo } from '@/types'

const TOKEN_KEY = 'ai_resume_token'
const USER_KEY = 'ai_resume_user'

export const useUserStore = defineStore('user', () => {
  const token = ref<string | null>(localStorage.getItem(TOKEN_KEY))
  const userInfo = ref<UserVo | null>(
    localStorage.getItem(USER_KEY) ? JSON.parse(localStorage.getItem(USER_KEY)!) : null
  )

  async function login(data: LoginDto) {
    const result = await loginApi(data)
    token.value = result.token
    userInfo.value = result.user
    localStorage.setItem(TOKEN_KEY, result.token)
    localStorage.setItem(USER_KEY, JSON.stringify(result.user))
  }

  async function register(data: RegisterDto) {
    await registerApi(data)
  }

  function logout() {
    token.value = null
    userInfo.value = null
    localStorage.removeItem(TOKEN_KEY)
    localStorage.removeItem(USER_KEY)
  }

  async function restoreSession() {
    const savedToken = localStorage.getItem(TOKEN_KEY)
    if (!savedToken) {
      token.value = null
      userInfo.value = null
      return
    }
    token.value = savedToken
    try {
      const user = await meApi()
      userInfo.value = user
      localStorage.setItem(USER_KEY, JSON.stringify(user))
    } catch {
      logout()
    }
  }

  return { token, userInfo, login, register, logout, restoreSession }
})