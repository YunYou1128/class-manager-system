<template>
  <div class="page">
    <header class="hero">
      <div class="kicker">M0 · 环境自检</div>
      <h1>高校学生信息管理系统</h1>
      <p class="sub">前端 Vue 3 + 后端 Spring Boot 3.5.16 + MySQL 8 —— 三者连通性检查</p>
    </header>

    <el-row :gutter="16">
      <el-col :xs="24" :md="12">
        <el-card shadow="never" class="card">
          <template #header>
            <div class="card-head">
              <span>后端 / 数据库</span>
              <el-tag v-if="ok" type="success" size="small">连通</el-tag>
              <el-tag v-else-if="failed" type="danger" size="small">失败</el-tag>
              <el-tag v-else type="info" size="small">检查中</el-tag>
            </div>
          </template>

          <el-skeleton v-if="loading" :rows="4" animated />

          <el-descriptions v-else-if="ok" :column="1" border size="small">
            <el-descriptions-item label="Java 版本">{{ data.javaVersion }}</el-descriptions-item>
            <el-descriptions-item label="服务器时间">{{ data.time }}</el-descriptions-item>
            <el-descriptions-item label="数据库表数">
              <b>{{ data.dbTableCount }}</b>
              <span class="hint">（预期 17）</span>
            </el-descriptions-item>
            <el-descriptions-item label="学生数">
              <b>{{ data.dbStudentCount }}</b>
              <span class="hint">（预期 8）</span>
            </el-descriptions-item>
            <el-descriptions-item label="职务数">
              <b>{{ data.dbPositionCount }}</b>
              <span class="hint">（预期 10）</span>
            </el-descriptions-item>
            <el-descriptions-item label="数据库连接">
              <el-tag :type="data.dbOk ? 'success' : 'danger'" size="small">
                {{ data.dbOk ? '正常' : '异常' }}
              </el-tag>
            </el-descriptions-item>
          </el-descriptions>

          <el-alert v-else :title="error || '无法连接后端'" type="error" :closable="false" show-icon />

          <el-button class="refresh" :loading="loading" @click="load">重新检测</el-button>
        </el-card>
      </el-col>

      <el-col :xs="24" :md="12">
        <el-card shadow="never" class="card">
          <template #header><div class="card-head"><span>M0 验收清单</span></div></template>
          <ul class="checklist">
            <li v-for="item in checklist" :key="item.text">
              <el-icon class="tick"><CircleCheckFilled /></el-icon>
              <span>{{ item.text }}</span>
            </li>
          </ul>
          <el-divider />
          <div class="next">
            下一步 M1：组织架构四级（学院 / 专业 / 班级 / 宿舍）的增删改查
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { CircleCheckFilled } from '@element-plus/icons-vue'
import { ping } from '../api/ping'

const loading = ref(true)
const ok = ref(false)
const failed = ref(false)
const error = ref('')
const data = ref({})

const checklist = [
  { text: 'Maven Wrapper 可用，无需单独安装 Maven' },
  { text: 'Spring Boot 3.5.16 + MyBatis-Plus 3.5.18 启动成功' },
  { text: 'Vue 3 + Element Plus 构建通过，代理到后端可用' },
  { text: '数据库迁移完成：29 张表 → 17 张表' },
  { text: '演示数据就位：1 学院 / 2 专业 / 2 班级 / 3 宿舍 / 8 学生' },
  { text: '职务字典 10 个（9 班级级 + 1 宿舍级）' },
  { text: '任职记录 5 条，含"班级级 + 宿舍级"双重任职用例' }
]

async function load() {
  loading.value = true
  error.value = ''
  try {
    const res = await ping()
    data.value = res.data || {}
    ok.value = true
    failed.value = false
  } catch (e) {
    ok.value = false
    failed.value = true
    error.value = e.message
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.page {
  max-width: 1100px;
  margin: 0 auto;
  padding: 40px 20px 60px;
}
.hero {
  margin-bottom: 26px;
}
.kicker {
  font-size: 12px;
  letter-spacing: 0.16em;
  color: #5b8cff;
  font-weight: 600;
  margin-bottom: 8px;
}
h1 {
  font-size: 26px;
  margin: 0 0 8px;
  color: #1f2430;
}
.sub {
  color: #6b7280;
  font-size: 14px;
  margin: 0;
}
.card {
  margin-bottom: 16px;
  border-radius: 10px;
}
.card-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-weight: 600;
  font-size: 14px;
}
.hint {
  color: #9ca3af;
  font-size: 12px;
  margin-left: 6px;
}
.refresh {
  margin-top: 16px;
}
.checklist {
  list-style: none;
  padding: 0;
  margin: 0;
}
.checklist li {
  display: flex;
  gap: 8px;
  align-items: flex-start;
  padding: 6px 0;
  font-size: 13.5px;
  color: #374151;
  line-height: 1.6;
}
.tick {
  color: #3fbf7f;
  margin-top: 3px;
  flex: 0 0 auto;
}
.next {
  font-size: 13px;
  color: #6b7280;
}
</style>
