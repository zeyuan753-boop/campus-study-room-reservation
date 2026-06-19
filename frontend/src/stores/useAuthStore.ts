import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { login as loginApi, register as registerApi } from '@/api/auth'
import router from '@/router'

export const useAuthStore = defineStore('auth', () => {
  const token = ref(localStorage.getItem('access_token') || '')
  // 从 localStorage 恢复 userInfo，避免刷新后丢失
  const savedUserInfo = localStorage.getItem('user_info')
  const userInfo = ref<any>(savedUserInfo ? JSON.parse(savedUserInfo) : null)

  const isLoggedIn = computed(() => !!token.value)
  const userRole = computed(() => userInfo.value?.role || '')

  /** 获取当前用户ID（多处容错） */
  function getUserId(): number {
    if (userInfo.value?.userId) return userInfo.value.userId
    if (userInfo.value?.id) return userInfo.value.id
    return 0
  }

  async function login(credentials: { studentId: string; password: string }) {
    const result = await loginApi(credentials)
    token.value = result.accessToken
    userInfo.value = result
    localStorage.setItem('access_token', result.accessToken)
    localStorage.setItem('refresh_token', result.refreshToken)
    localStorage.setItem('user_info', JSON.stringify(result))
    // 不在 store 中调用 router.push，由 LoginView 控制跳转
  }

  async function register(data: any) {
    await registerApi(data)
    router.push('/login')
  }

  function logout() {
    token.value = ''
    userInfo.value = null
    localStorage.removeItem('access_token')
    localStorage.removeItem('refresh_token')
    localStorage.removeItem('user_info')
    router.push('/login')
  }

  return { token, userInfo, isLoggedIn, userRole, getUserId, login, register, logout }
})
