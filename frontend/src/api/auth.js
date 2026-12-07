import request from './request'

export const authApi = {
  login: (data) => request.post('/auth/login', data),
  logout: () => request.post('/auth/logout'),
  // 静默：登录页首次探测登录态时不该弹错误提示
  me: () => request.get('/auth/me', { silent: true })
}
