import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '../router'

/**
 * 统一请求封装：
 * - 自动带 Bearer token
 * - 401 清理登录态回登录页
 * - 4xx 直接弹后端 message（后端不用 200 包裹错误）
 */
const request = axios.create({
  baseURL: '/api',
  timeout: 20000
})

const TOKEN_KEY = 'travelshot_token'
const USER_KEY = 'travelshot_user'
const PERM_KEY = 'travelshot_perms'

request.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_KEY)
  if (token) {
    config.headers.Authorization = 'Bearer ' + token
  }
  return config
})

request.interceptors.response.use(
  (res) => res.data,
  (err) => {
    const status = err.response ? err.response.status : 0
    const msg =
      (err.response && err.response.data && err.response.data.message) || err.message || '网络异常'
    if (status === 401) {
      localStorage.removeItem(TOKEN_KEY)
      localStorage.removeItem(USER_KEY)
      localStorage.removeItem(PERM_KEY)
      if (router.currentRoute.value.path !== '/login') {
        ElMessage.error(msg)
        router.replace('/login')
      }
    } else {
      ElMessage.error(msg)
    }
    return Promise.reject(err)
  }
)

export { TOKEN_KEY, USER_KEY, PERM_KEY }
export default request
