import request from './request'

export const studentApi = {
  page: (params) => request.get('/students', { params }),
  detail: (id) => request.get(`/students/${id}`),
  create: (data) => request.post('/students', data),
  update: (id, data) => request.put(`/students/${id}`, data),
  remove: (id) => request.delete(`/students/${id}`),

  // 学生本人
  me: () => request.get('/students/me'),
  updateMe: (data) => request.put('/students/me', data),

  // 学籍异动
  recordChange: (id, data) => request.post(`/students/${id}/changes`, data),

  // Excel
  exportExcel: (params) => request.get('/students/export', { params, responseType: 'blob' }),
  downloadTemplate: () => request.get('/students/import-template', { responseType: 'blob' }),
  importExcel: (file) => {
    const fd = new FormData()
    fd.append('file', file)
    return request.post('/students/import', fd, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  }
}

export const STATUS_OPTIONS = [
  { value: 1, label: '在读' },
  { value: 2, label: '休学' },
  { value: 3, label: '保留学籍' },
  { value: 4, label: '转学' },
  { value: 5, label: '退学' },
  { value: 6, label: '毕业' },
  { value: 7, label: '结业' }
]

export const GENDER_OPTIONS = [
  { value: 0, label: '未知' },
  { value: 1, label: '男' },
  { value: 2, label: '女' }
]

export const statusLabel = (v) => STATUS_OPTIONS.find((s) => s.value === v)?.label || v
export const genderLabel = (v) => GENDER_OPTIONS.find((s) => s.value === v)?.label || v

/** 状态标签颜色：在读绿、休学/保留黄、退学红、毕业灰 */
export function statusTagType(v) {
  if (v === 1) return 'success'
  if (v === 2 || v === 3) return 'warning'
  if (v === 4 || v === 5) return 'danger'
  return 'info'
}
