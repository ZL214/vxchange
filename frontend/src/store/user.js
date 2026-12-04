import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { authApi, notifyApi } from '@/api'

export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem('vx_token') || '')
  const user = ref(JSON.parse(localStorage.getItem('vx_user') || 'null'))
  const unread = ref(0)

  const isLogin = computed(() => !!token.value)
  const isAdmin = computed(() => user.value?.role === 'ADMIN')

  function setAuth(data) {
    token.value = data.token
    user.value = data.user
    localStorage.setItem('vx_token', data.token)
    localStorage.setItem('vx_user', JSON.stringify(data.user))
  }

  async function login(form) {
    const data = await authApi.login(form)
    setAuth(data)
    return data
  }

  async function register(form) {
    const data = await authApi.register(form)
    setAuth(data)
    return data
  }

  async function refreshMe() {
    if (!token.value) return null
    const data = await authApi.me()
    user.value = data
    localStorage.setItem('vx_user', JSON.stringify(data))
    return data
  }

  async function loadUnread() {
    if (!token.value) return
    try {
      const data = await notifyApi.unreadCount()
      unread.value = data.count || 0
    } catch (e) {
      unread.value = 0
    }
  }

  function logout() {
    token.value = ''
    user.value = null
    unread.value = 0
    localStorage.removeItem('vx_token')
    localStorage.removeItem('vx_user')
  }

  return { token, user, unread, isLogin, isAdmin, login, register, refreshMe, logout, loadUnread, setAuth }
})
