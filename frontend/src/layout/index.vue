<template>
  <el-container class="layout">
    <el-aside width="220px" class="aside">
      <div class="logo">
        <div class="logo-title">学生信息管理</div>
        <div class="logo-sub">高校 · M2 权限</div>
      </div>

      <el-menu
        :default-active="activeMenu"
        router
        class="menu"
        background-color="#1f2430"
        text-color="#a8b1c1"
        active-text-color="#ffffff"
      >
        <!-- 学生本人入口：只要账号绑定了学生档案就显示 -->
        <el-menu-item v-if="store.hasStudentProfile" index="/my">
          <el-icon><Postcard /></el-icon>
          <span>我的档案</span>
        </el-menu-item>

        <!-- 学生档案列表：只有「能看到超出本人」的身份才显示 -->
        <el-menu-item v-if="store.hasBroadScope" index="/student">
          <el-icon><UserFilled /></el-icon>
          <span>学生档案</span>
        </el-menu-item>

        <!-- 班级事务：所有登录用户都能查看 -->
        <el-menu-item index="/affair">
          <el-icon><Bell /></el-icon>
          <span>班级事务</span>
        </el-menu-item>

        <el-sub-menu v-if="hasOrgMenu" index="org">
          <template #title>
            <el-icon><OfficeBuilding /></el-icon>
            <span>组织架构</span>
          </template>
          <el-menu-item v-if="has('org:college:read')" index="/org/college">学院管理</el-menu-item>
          <el-menu-item v-if="has('org:major:read')" index="/org/major">专业管理</el-menu-item>
          <el-menu-item v-if="has('org:clazz:read')" index="/org/clazz">班级管理</el-menu-item>
          <el-menu-item v-if="has('org:dorm:read')" index="/org/dorm">宿舍管理</el-menu-item>
          <el-menu-item v-if="has('org:clazz:read')" index="/org/tree">组织树</el-menu-item>
        </el-sub-menu>

        <el-sub-menu v-if="hasSystemMenu" index="system">
          <template #title>
            <el-icon><Setting /></el-icon>
            <span>系统管理</span>
          </template>
          <el-menu-item v-if="has('recycle:read')" index="/recycle">回收站</el-menu-item>
          <el-menu-item v-if="has('system:audit')" index="/audit">操作日志</el-menu-item>
        </el-sub-menu>

        <el-menu-item index="/check">
          <el-icon><Monitor /></el-icon>
          <span>环境自检</span>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="header">
        <div class="crumb">{{ currentTitle }}</div>

        <div class="right">
          <el-tooltip :content="`可见范围：${store.scopeText}`" placement="bottom">
            <el-tag size="small" type="info" effect="plain" class="scope-tag">
              可见：{{ store.scopeText }}
            </el-tag>
          </el-tooltip>

          <div class="user">
            <el-avatar :size="26" class="avatar">{{ (store.realName || '?').slice(0, 1) }}</el-avatar>
            <div class="user-meta">
              <div class="user-name">{{ store.realName }}</div>
              <div class="user-role">{{ store.roleText }}</div>
            </div>
          </div>

          <el-button link type="primary" @click="onLogout">退出</el-button>
        </div>
      </el-header>

      <el-main class="main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import { OfficeBuilding, Monitor, UserFilled, Postcard, Setting, Bell } from '@element-plus/icons-vue'
import { useUserStore } from '../stores/user'

const route = useRoute()
const router = useRouter()
const store = useUserStore()

const activeMenu = computed(() => route.path)
const currentTitle = computed(() => route.meta?.title || '')

const has = (code) => store.hasPerm(code)
const hasOrgMenu = computed(() =>
  ['org:college:read', 'org:major:read', 'org:clazz:read', 'org:dorm:read'].some((c) => store.hasPerm(c))
)
const hasSystemMenu = computed(() =>
  ['recycle:read', 'system:audit'].some((c) => store.hasPerm(c))
)

async function onLogout() {
  try {
    await ElMessageBox.confirm('确定退出登录吗？', '退出', {
      confirmButtonText: '退出',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  await store.logout()
  router.replace('/login')
}
</script>

<style scoped>
.layout {
  height: 100vh;
}
.aside {
  background: #1f2430;
  display: flex;
  flex-direction: column;
}
.logo {
  padding: 18px 20px 14px;
  border-bottom: 1px solid #2b3242;
}
.logo-title {
  color: #fff;
  font-size: 15px;
  font-weight: 600;
  letter-spacing: 0.02em;
}
.logo-sub {
  color: #6e7889;
  font-size: 12px;
  margin-top: 2px;
}
.menu {
  border-right: none;
  flex: 1;
}
.header {
  background: #fff;
  border-bottom: 1px solid #e6e8ee;
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 56px;
}
.crumb {
  font-size: 14px;
  font-weight: 600;
  color: #1f2430;
}
.right {
  display: flex;
  align-items: center;
  gap: 14px;
}
.scope-tag {
  cursor: default;
}
.user {
  display: flex;
  align-items: center;
  gap: 8px;
}
.avatar {
  background: #5b8cff;
  font-size: 13px;
}
.user-meta {
  line-height: 1.25;
}
.user-name {
  font-size: 13px;
  color: #1f2430;
  font-weight: 500;
}
.user-role {
  font-size: 11.5px;
  color: #9ca3af;
}
.main {
  background: #f5f7fa;
  padding: 18px;
}
</style>
