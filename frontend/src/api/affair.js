import request from './request'

/**
 * 事务接口封装。
 * 注意 DELETE 后端返回 204 无响应体，拦截器会拿到空串，调用方不要读 res.data。
 */
export const affairApi = {
  page: (params) => request.get('/affairs', { params }),
  detail: (id) => request.get(`/affairs/${id}`),
  create: (data) => request.post('/affairs', data),
  update: (id, data) => request.put(`/affairs/${id}`, data),
  remove: (id) => request.delete(`/affairs/${id}`)
}

export const TYPE_OPTIONS = [
  { value: 'NOTICE', label: '通知' },
  { value: 'ACTIVITY', label: '活动' },
  { value: 'DUTY', label: '值日' },
  { value: 'OTHER', label: '其他' }
]

export const AFFAIR_STATUS_OPTIONS = [
  { value: 'PUBLISHED', label: '已发布' },
  { value: 'CLOSED', label: '已结束' }
]

export const typeLabel = (v) => TYPE_OPTIONS.find((t) => t.value === v)?.label || v
export const affairStatusLabel = (v) => AFFAIR_STATUS_OPTIONS.find((s) => s.value === v)?.label || v

/** 类型标签配色：活动绿、值日橙、通知蓝、其他灰 */
export function typeTagType(v) {
  if (v === 'ACTIVITY') return 'success'
  if (v === 'DUTY') return 'warning'
  if (v === 'NOTICE') return 'primary'
  return 'info'
}

export function affairStatusTagType(v) {
  return v === 'PUBLISHED' ? 'success' : 'info'
}

/** 后端返回 ISO 串（2026-12-04T20:03:11），表格里显示成 2026-12-04 20:03 */
export function fmtTime(s) {
  if (!s) return ''
  return s.replace('T', ' ').slice(0, 16)
}
