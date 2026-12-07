import request from './request'

/* ---------------- 学院 ---------------- */
export const collegeApi = {
  page: (params) => request.get('/colleges', { params }),
  options: () => request.get('/colleges/options'),
  create: (data) => request.post('/colleges', data),
  update: (id, data) => request.put(`/colleges/${id}`, data),
  remove: (id) => request.delete(`/colleges/${id}`)
}

/* ---------------- 专业 ---------------- */
export const majorApi = {
  page: (params) => request.get('/majors', { params }),
  options: (collegeId) => request.get('/majors/options', { params: { collegeId } }),
  create: (data) => request.post('/majors', data),
  update: (id, data) => request.put(`/majors/${id}`, data),
  remove: (id) => request.delete(`/majors/${id}`)
}

/* ---------------- 班级 ---------------- */
export const clazzApi = {
  page: (params) => request.get('/clazzes', { params }),
  options: (majorId) => request.get('/clazzes/options', { params: { majorId } }),
  create: (data) => request.post('/clazzes', data),
  update: (id, data) => request.put(`/clazzes/${id}`, data),
  remove: (id) => request.delete(`/clazzes/${id}`)
}

/* ---------------- 宿舍 ---------------- */
export const dormApi = {
  page: (params) => request.get('/dorms', { params }),
  options: (clazzId) => request.get('/dorms/options', { params: { clazzId } }),
  create: (data) => request.post('/dorms', data),
  update: (id, data) => request.put(`/dorms/${id}`, data),
  remove: (id) => request.delete(`/dorms/${id}`)
}

/* ---------------- 组织树 / 教师 ---------------- */
export const orgApi = {
  tree: () => request.get('/org/tree'),
  teachers: () => request.get('/teachers')
}

/* 字典常量（与后端 edu_level 对应） */
export const EDU_LEVELS = [
  { value: 1, label: '本科' },
  { value: 2, label: '专科' },
  { value: 3, label: '专升本' },
  { value: 4, label: '研究生' }
]

export const GENDERS = [
  { value: 0, label: '混住' },
  { value: 1, label: '男' },
  { value: 2, label: '女' }
]
