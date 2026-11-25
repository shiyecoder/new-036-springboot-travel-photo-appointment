import { reactive } from 'vue'
import { getMenus } from '../api'
import { TOKEN_KEY, USER_KEY, PERM_KEY } from '../api/request'

/**
 * 轻量全局状态：登录态、用户信息、权限点、动态菜单。
 * 不引入 Pinia，刷新后从 localStorage 恢复。
 */
const saved = {
  token: localStorage.getItem(TOKEN_KEY) || '',
  user: JSON.parse(localStorage.getItem(USER_KEY) || 'null'),
  permissions: JSON.parse(localStorage.getItem(PERM_KEY) || '[]')
}

export const store = reactive({
  token: saved.token,
  user: saved.user,
  permissions: saved.permissions,
  menus: [],
  alertCount: 0,

  get isLogin() {
    return !!this.token
  },
  get roleCode() {
    return this.user ? this.user.roleCode : ''
  },
  get isCustomer() {
    return this.roleCode === 'customer'
  },
  get isManager() {
    return this.roleCode === 'manager'
  },
  get isPhotographer() {
    return this.roleCode === 'photographer'
  },
  get isRetoucher() {
    return this.roleCode === 'retoucher'
  },
  get roleName() {
    return this.user ? this.user.roleName || this.roleCode : ''
  },
  get displayName() {
    return this.user ? this.user.realName || this.user.username : ''
  },
  get avatar() {
    return this.user ? this.user.avatar : ''
  },

  setLogin(data) {
    this.token = data.token
    this.user = data.userInfo
    this.permissions = data.permissions || []
    this.menus = []
    localStorage.setItem(TOKEN_KEY, data.token)
    localStorage.setItem(USER_KEY, JSON.stringify(data.userInfo))
    localStorage.setItem(PERM_KEY, JSON.stringify(this.permissions))
  },

  setUser(user) {
    this.user = { ...this.user, ...user }
    localStorage.setItem(USER_KEY, JSON.stringify(this.user))
  },

  async loadMenus() {
    if (this.menus.length) return this.menus
    const res = await getMenus()
    this.menus = res.data || []
    return this.menus
  },

  clear() {
    this.token = ''
    this.user = null
    this.permissions = []
    this.menus = []
    localStorage.removeItem(TOKEN_KEY)
    localStorage.removeItem(USER_KEY)
    localStorage.removeItem(PERM_KEY)
  },

  can(perm) {
    return this.permissions.includes(perm)
  }
})
