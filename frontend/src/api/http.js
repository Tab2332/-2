import axios from 'axios'
import { ElMessage } from 'element-plus'
import { getToken, clearAuth } from '@/utils/auth'

const http = axios.create({
  baseURL: '/api',
  timeout: 15000
})

// 请求拦截器：每个请求自动从 localStorage 读取 JWT 并附上 Authorization: Bearer <token>，业务代码不用重复处理
http.interceptors.request.use((config) => {
  const token = getToken()
  if (token) {
    config.headers.Authorization = 'Bearer ' + token
  }
  return config
})

// 统一处理后端返回的业务错误（HTTP 4xx/5xx 响应体或 HTTP 200 但 code !== 200）
// 后端异常也返回真实 HTTP 状态码，前端在错误分支里读取响应体的 code 和 message：
// 解包成功时直接返回 data，业务代码拿到的就是数据本身；401 清除本地登录态并带 redirect 跳登录页
function rejectWithMessage(res) {
  const code = res.code
  const message = res.message || '操作失败'
  if (code === 401) {
    clearAuth()
    const isLoginPage = window.location.pathname.startsWith('/login')
    if (!isLoginPage) {
      ElMessage.warning(message || '登录状态已失效，请重新登录')
      const redirect = encodeURIComponent(window.location.pathname + window.location.search)
      setTimeout(() => {
        window.location.href = '/login?redirect=' + redirect
      }, 350)
    } else {
      ElMessage.error(message || '请先登录')
    }
  } else {
    ElMessage.error(message)
  }
  const err = new Error(message)
  err.code = code
  return Promise.reject(err)
}

http.interceptors.response.use(
  (response) => {
    const res = response.data
    if (res && typeof res === 'object' && 'code' in res) {
      if (res.code === 200) return res.data
      return rejectWithMessage(res)
    }
    return res
  },
  (error) => {
    const res = error.response && error.response.data
    if (res && typeof res === 'object' && 'code' in res) {
      return rejectWithMessage(res)
    }
    if (error.code === 'ECONNABORTED') {
      ElMessage.error('请求超时，请稍后重试')
    } else if (error.response) {
      // 收到了 HTTP 响应但不是统一的 Result 结构（例如网关 502 返回 HTML 页面）
      ElMessage.error(`请求失败（HTTP ${error.response.status}），请稍后重试`)
    } else {
      ElMessage.error('网络异常，请确认后端服务已启动')
    }
    return Promise.reject(error)
  }
)

export default http
