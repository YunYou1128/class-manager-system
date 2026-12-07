import { createRouter, createWebHistory } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '../stores/user'

const routes = [
  {
    path: '/login',
    name: 'login',
    component: () => import('../views/LoginView.vue'),
    meta: { public: true, title: '登录' }
  },
  {
    path: '/',
    component: () => import('../layout/index.vue'),
    redirect: '/student',
    children: [
      {
        path: 'org/college',
        name: 'org-college',
        component: () => import('../views/org/CollegeView.vue'),
        meta: { title: '学院管理', perm: 'org:college:read' }
      },
      {
        path: 'org/major',
        name: 'org-major',
        component: () => import('../views/org/MajorView.vue'),
        meta: { title: '专业管理', perm: 'org:major:read' }
      },
      {
        path: 'org/clazz',
        name: 'org-clazz',
        component: () => import('../views/org/ClazzView.vue'),
        meta: { title: '班级管理', perm: 'org:clazz:read' }
      },
      {
        path: 'org/dorm',
        name: 'org-dorm',
        component: () => import('../views/org/DormView.vue'),
        meta: { title: '宿舍管理', perm: 'org:dorm:read' }
      },
      {
        path: 'org/tree',
        name: 'org-tree',
        component: () => import('../views/org/TreeView.vue'),
        meta: { title: '组织树', perm: 'org:clazz:read' }
      },
      {
        path: 'my',
        name: 'my-profile',
        component: () => import('../views/student/MyProfileView.vue'),
        meta: { title: '我的档案', perm: 'student:read', requireProfile: true }
      },
      {
        path: 'student',
        name: 'student-list',
        component: () => import('../views/student/StudentListView.vue'),
        meta: { title: '学生档案', perm: 'student:read', requireBroadScope: true }
      },
      {
        path: 'student/new',
        name: 'student-create',
        component: () => import('../views/student/StudentFormView.vue'),
        meta: { title: '新增学生', perm: 'student:create', requireBroadScope: true }
      },
      {
        path: 'student/:id/edit',
        name: 'student-edit',
        component: () => import('../views/student/StudentFormView.vue'),
        meta: { title: '编辑学生', perm: 'student:update', requireBroadScope: true }
      },
      {
        path: 'student/:id',
        name: 'student-detail',
        component: () => import('../views/student/StudentDetailView.vue'),
        meta: { title: '学生详情', perm: 'student:read', requireBroadScope: true }
      },
      {
        path: 'affair',
        name: 'affair',
        component: () => import('../views/affair/AffairView.vue'),
        // 不设 perm：所有登录用户都能看班级事务，越权由后端按「发布人本人或管理员」判定
        meta: { title: '班级事务' }
      },
      {
        path: 'recycle',
        name: 'recycle',
        component: () => import('../views/system/RecycleView.vue'),
        meta: { title: '回收站', perm: 'recycle:read' }
      },
      {
        path: 'audit',
        name: 'audit',
        component: () => import('../views/system/AuditLogView.vue'),
        meta: { title: '操作日志', perm: 'system:audit' }
      },
      {
        path: 'check',
        name: 'check',
        component: () => import('../views/M0Check.vue'),
        meta: { title: '环境自检' }
      }
    ]
  }
]

const router = createRouter({
  // history 模式。打包进单 jar 后需要服务端 fallback，否则刷新 404
  // （见技术落地方案 v3.0 §2.4）
  history: createWebHistory(),
  routes
})

router.beforeEach(async (to) => {
  const store = useUserStore()

  if (to.meta.public) {
    return true
  }

  if (!store.loaded) {
    await store.fetchMe()
  }

  if (!store.isLogin) {
    return {
      path: '/login',
      query: to.fullPath && to.fullPath !== '/' ? { redirect: to.fullPath } : {}
    }
  }

  // 前端拦一道只为体验；真正的权限判定在后端 @RequirePermission
  if (to.meta.perm && !store.hasPerm(to.meta.perm)) {
    ElMessage.warning('没有访问该页面的权限')
    return { path: '/check' }
  }

  // 需要「账号已绑定学生档案」的页面（我的档案）
  if (to.meta.requireProfile && !store.hasStudentProfile) {
    ElMessage.warning('当前账号未绑定学生档案')
    return { path: store.hasBroadScope ? '/student' : '/check' }
  }

  // 需要「可见范围超出本人」的页面（学生列表 / 详情 / 编辑）
  // 纯学生只能看自己，进这些页面只会拿到 403，直接拦在门口
  if (to.meta.requireBroadScope && !store.hasBroadScope) {
    ElMessage.warning('没有访问该页面的权限')
    return { path: store.hasStudentProfile ? '/my' : '/check' }
  }

  return true
})

router.afterEach((to) => {
  document.title = to.meta.title ? `${to.meta.title} · 学生信息管理` : '学生信息管理'
})

export default router
