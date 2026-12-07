import request from './request'

export const positionApi = {
  /** 职务字典（管理员可任命的 10 个职务） */
  list: () => request.get('/positions'),

  /** 某学生的任职记录 */
  byStudent: (studentId) => request.get(`/students/${studentId}/positions`),

  /** 任命（归属由后端按职务范围推导，前端不传班级/宿舍） */
  appoint: (studentId, data) => request.post(`/students/${studentId}/positions`, data),

  /** 免职 */
  dismiss: (studentId, recordId) => request.delete(`/students/${studentId}/positions/${recordId}`)
}
