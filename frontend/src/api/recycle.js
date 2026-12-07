import request from './request'

export const recycleApi = {
  /** 已删除的学生档案 */
  page: (params) => request.get('/recycle/students', { params }),

  /** 恢复，返回 warnings 数组 */
  restore: (id) => request.post(`/recycle/students/${id}/restore`),

  /** 彻底删除（不可恢复） */
  purge: (id) => request.delete(`/recycle/students/${id}`)
}
