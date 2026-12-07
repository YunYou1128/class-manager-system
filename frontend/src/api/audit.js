import request from './request'

export const auditApi = {
  page: (params) => request.get('/audit-logs', { params }),
  actions: () => request.get('/audit-logs/actions')
}

/** detail 是 JSON 字符串，展示前格式化 */
export function prettyDetail(detail) {
  if (!detail) return '—'
  try {
    return JSON.stringify(JSON.parse(detail), null, 2)
  } catch {
    return detail
  }
}

/** 把 student.create 这类动作名映射成中文，未知的保留原样 */
const ACTION_LABELS = {
  'auth.login': '登录',
  'auth.logout': '退出登录',
  'student.create': '新增学生',
  'student.update': '修改学生',
  'student.delete': '删除学生',
  'student.update_self': '修改本人联系方式',
  'student.change': '登记学籍异动',
  'student.import': '批量导入学生',
  'position.assign': '任命职务',
  'position.revoke': '免去职务',
  'recycle.restore': '恢复档案',
  'recycle.purge': '彻底删除档案',
  'org.college.create': '新增学院',
  'org.college.update': '修改学院',
  'org.college.delete': '删除学院',
  'org.major.create': '新增专业',
  'org.major.update': '修改专业',
  'org.major.delete': '删除专业',
  'org.clazz.create': '新增班级',
  'org.clazz.update': '修改班级',
  'org.clazz.delete': '删除班级',
  'org.dorm.create': '新增宿舍',
  'org.dorm.update': '修改宿舍',
  'org.dorm.delete': '删除宿舍'
}

export const actionLabel = (code) => ACTION_LABELS[code] || code
