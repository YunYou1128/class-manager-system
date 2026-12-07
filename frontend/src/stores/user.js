import { defineStore } from 'pinia'
import { authApi } from '../api/auth'

export const useUserStore = defineStore('user', {
  state: () => ({
    user: null,
    loaded: false
  }),

  getters: {
    isLogin: (s) => !!s.user,
    perms: (s) => s.user?.perms || [],
    roles: (s) => s.user?.roles || [],
    realName: (s) => s.user?.realName || '',
    scopeText: (s) => s.user?.scope?.describe || '',

    /** 账号是否绑定了学生档案（决定是否显示「我的档案」） */
    hasStudentProfile: (s) => s.user?.studentId != null,

    /**
     * 是否拥有「超出本人」的可见范围。
     * 用来决定是否显示学生档案列表：纯学生只该看到「我的档案」。
     */
    hasBroadScope: (s) => {
      const sc = s.user?.scope
      if (!sc) return false
      return (
        sc.all === true ||
        (Array.isArray(sc.clazzIds) && sc.clazzIds.length > 0) ||
        (Array.isArray(sc.dormIds) && sc.dormIds.length > 0)
      )
    },

    roleText: (s) => {
      const map = {
        admin: '教务管理员',
        counselor: '辅导员',
        committee: '班委/舍长',
        student: '学生'
      }
      return (s.user?.roles || []).map((r) => map[r] || r).join(' / ')
    }
  },

  actions: {
    async login(payload) {
      const res = await authApi.login(payload)
      this.user = res.data
      this.loaded = true
      return res.data
    },

    /** 应用启动时探测一次登录态；失败不抛错，交给路由守卫决定跳转 */
    async fetchMe() {
      try {
        const res = await authApi.me()
        this.user = res.data
      } catch {
        this.user = null
      } finally {
        this.loaded = true
      }
      return this.user
    },

    async logout() {
      try {
        await authApi.logout()
      } finally {
        this.user = null
      }
    },

    hasPerm(code) {
      return this.perms.includes(code)
    }
  }
})
