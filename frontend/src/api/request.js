import axios from 'axios'
import { ElMessage } from 'element-plus'

const request = axios.create({
  baseURL: '/api',
  timeout: 15000,
  // 会话用 httpOnly Cookie，前端不需要也不应该读 token
  withCredentials: true
})

request.interceptors.response.use(
  (res) => {
    // 文件下载（blob）不走 { code, message, data } 约定
    if (res.config?.responseType === 'blob') {
      return res.data
    }
    const body = res.data
    if (body && body.code !== 0) {
      ElMessage.error(body.message || '请求失败')
      return Promise.reject(new Error(body.message || '请求失败'))
    }
    return body
  },
  (err) => {
    const status = err.response?.status
    const cfg = err.config || {}

    if (status === 401) {
      if (!cfg.silent) ElMessage.warning('登录已过期，请重新登录')
      const here = window.location.pathname + window.location.search
      if (!here.startsWith('/login')) {
        window.location.href = `/login?redirect=${encodeURIComponent(here)}`
      }
      return Promise.reject(err)
    }

    if (status === 403) {
      const msg = err.response?.data?.message || '无访问权限'
      if (!cfg.silent) ElMessage.error(msg)
      return Promise.reject(err)
    }

    if (!cfg.silent) {
      ElMessage.error(err.response?.data?.message || err.message || '网络错误')
    }
    return Promise.reject(err)
  }
)

export default request
