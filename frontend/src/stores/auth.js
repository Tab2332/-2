import { defineStore } from 'pinia'
import { getToken, getStoredUser, setAuth, setStoredUser, clearAuth } from '@/utils/auth'
import { authApi, userApi } from '@/api'

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: getToken(),
    user: getStoredUser()
  }),
  getters: {
    isLogin: (state) => !!state.token,
    isAdmin: (state) => !!state.user && state.user.role === 'ADMIN',
    displayName: (state) => (state.user ? state.user.nickname || state.user.username : '')
  },
  actions: {
    // 登录成功后把 token 和用户信息持久化到 localStorage（gr_token / gr_user），刷新页面仍保持登录态；
    // 令牌是否真正有效最终由后端拦截器查 Redis 白名单决定，前端只负责携带和展示
    async login(form) {
      const data = await authApi.login(form)
      this.token = data.token
      this.user = data.user
      setAuth(data.token, data.user)
      return data.user
    },
    async logout() {
      try {
        if (this.token) await authApi.logout()
      } catch (e) {
        // 令牌可能已失效，忽略即可
      }
      this.reset()
    },
    reset() {
      this.token = ''
      this.user = null
      clearAuth()
    },
    async refreshProfile() {
      if (!this.token) return null
      const user = await userApi.profile()
      this.user = user
      setStoredUser(user)
      return user
    },
    setUserLocal(user) {
      this.user = user
      setStoredUser(user)
    }
  }
})
