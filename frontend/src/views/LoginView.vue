<template>
  <div class="login-page">
    <div class="login-card">
      <div class="brand">
        <div class="kicker">UNIVERSITY STUDENT INFORMATION SYSTEM</div>
        <h1>高校学生信息管理系统</h1>
        <p class="sub">请使用管理员或辅导员账号登录</p>
      </div>

      <el-form ref="formRef" :model="form" :rules="rules" @keyup.enter="submit">
        <el-form-item prop="username">
          <el-input v-model="form.username" size="large" placeholder="账号" autocomplete="username">
            <template #prefix><el-icon><User /></el-icon></template>
          </el-input>
        </el-form-item>
        <el-form-item prop="password">
          <el-input
            v-model="form.password"
            type="password"
            size="large"
            placeholder="密码"
            show-password
            autocomplete="current-password"
          >
            <template #prefix><el-icon><Lock /></el-icon></template>
          </el-input>
        </el-form-item>
        <el-button type="primary" size="large" class="submit" :loading="loading" @click="submit">
          登 录
        </el-button>
      </el-form>

      <el-divider>演示账号（密码均为 123456）</el-divider>
      <div class="demo">
        <div v-for="d in demos" :key="d.u" class="demo-item" @click="fill(d.u)">
          <span class="demo-name">{{ d.n }}</span>
          <span class="demo-user">{{ d.u }}</span>
          <span class="demo-scope">{{ d.s }}</span>
        </div>
      </div>
      <p class="tip">点击任一行可自动填入。这些账号仅用于开发演示，正式部署前请删除。</p>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Lock, User } from '@element-plus/icons-vue'
import { useUserStore } from '../stores/user'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const formRef = ref()
const loading = ref(false)
const form = reactive({ username: 'admin', password: '123456' })

const rules = {
  username: [{ required: true, message: '请输入账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const demos = [
  { n: '教务管理员', u: 'admin', s: '全部数据' },
  { n: '辅导员', u: 'counselor1', s: '软件工程2401班' },
  { n: '团支书兼舍长', u: 's2024010104', s: '2401班 + 415宿舍' },
  { n: '舍长', u: 's2024010102', s: '仅412宿舍' },
  { n: '学生（无职务）', u: 's2024010103', s: '仅本人' }
]

function fill(u) {
  form.username = u
  form.password = '123456'
}

async function submit() {
  await formRef.value.validate()
  loading.value = true
  try {
    const me = await userStore.login({ ...form })
    ElMessage.success(`欢迎，${me.realName}`)
    const redirect = route.query.redirect
    // 只允许站内相对路径，防开放重定向
    await router.replace(typeof redirect === 'string' && redirect.startsWith('/') ? redirect : '/')
  } catch {
    // 错误提示已由 axios 拦截器统一处理
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #1f2430;
  padding: 24px;
}
.login-card {
  width: 100%;
  max-width: 420px;
  background: #fff;
  border-radius: 14px;
  padding: 34px 34px 26px;
  box-shadow: 0 12px 40px rgba(0, 0, 0, 0.28);
}
.kicker {
  font-size: 11px;
  letter-spacing: 0.14em;
  color: #5b8cff;
  font-weight: 600;
}
h1 {
  font-size: 21px;
  margin: 8px 0 6px;
  color: #1f2430;
}
.sub {
  font-size: 13px;
  color: #6b7280;
  margin: 0 0 22px;
}
.submit {
  width: 100%;
  margin-top: 4px;
}
.demo {
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.demo-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 7px 10px;
  border: 1px solid #e6e8ee;
  border-radius: 7px;
  cursor: pointer;
  font-size: 12.5px;
  transition: all 0.15s;
}
.demo-item:hover {
  border-color: #5b8cff;
  background: #f5f8ff;
}
.demo-name {
  color: #1f2430;
  font-weight: 500;
  width: 96px;
  flex: 0 0 auto;
}
.demo-user {
  font-family: Consolas, monospace;
  color: #5b8cff;
}
.demo-scope {
  margin-left: auto;
  color: #9ca3af;
}
.tip {
  font-size: 11.5px;
  color: #9ca3af;
  margin: 12px 0 0;
  line-height: 1.6;
}
</style>
