<template>
  <el-card shadow="never" class="page-card">
    <div class="toolbar">
      <el-input
        v-model="query.keyword"
        placeholder="搜索学号或姓名"
        clearable
        style="width: 240px"
        @keyup.enter="reload"
        @clear="reload"
      >
        <template #prefix><el-icon><Search /></el-icon></template>
      </el-input>
      <el-button type="primary" plain @click="reload">查询</el-button>
      <div class="spacer" />
      <span class="muted">回收站里的档案可以恢复；彻底删除后无法找回</span>
    </div>

    <el-alert
      type="info"
      :closable="false"
      show-icon
      class="tip"
      title="学生档案被删除后进入这里，仍占用原学号与身份证号。若要重新录入同一学号，需先在此恢复或彻底删除原档案。"
    />

    <el-table v-loading="loading" :data="rows" border stripe>
      <el-table-column prop="studentNo" label="学号" width="130" />
      <el-table-column prop="name" label="姓名" width="110" />
      <el-table-column label="性别" width="70" align="center">
        <template #default="{ row }">{{ genderLabel(row.gender) }}</template>
      </el-table-column>
      <el-table-column prop="collegeName" label="学院" min-width="170" show-overflow-tooltip />
      <el-table-column prop="majorName" label="专业" min-width="130" show-overflow-tooltip />
      <el-table-column label="班级" min-width="140">
        <template #default="{ row }">
          <span v-if="row.clazzName">{{ row.clazzName }}</span>
          <span v-else class="muted">未分班</span>
        </template>
      </el-table-column>
      <el-table-column prop="deletedAt" label="删除时间" width="160" align="center" />
      <el-table-column label="最后操作人" width="120">
        <template #default="{ row }">{{ row.lastOperatorName || '—' }}</template>
      </el-table-column>
      <el-table-column label="操作" width="170" fixed="right" align="center">
        <template #default="{ row }">
          <el-button v-if="$hasPerm('recycle:restore')" link type="primary" @click="doRestore(row)">
            恢复
          </el-button>
          <el-button v-if="$hasPerm('recycle:purge')" link type="danger" @click="doPurge(row)">
            彻底删除
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination
      v-model:current-page="query.page"
      v-model:page-size="query.pageSize"
      class="pager"
      background
      layout="total, sizes, prev, pager, next"
      :page-sizes="[10, 20, 50]"
      :total="total"
      @change="load"
    />
  </el-card>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search } from '@element-plus/icons-vue'
import { recycleApi } from '../../api/recycle'
import { genderLabel } from '../../api/student'

const loading = ref(false)
const rows = ref([])
const total = ref(0)
const query = reactive({ keyword: '', page: 1, pageSize: 10 })

async function load() {
  loading.value = true
  try {
    const res = await recycleApi.page({ ...query })
    rows.value = res.data.list
    total.value = res.data.total
  } finally {
    loading.value = false
  }
}

function reload() {
  query.page = 1
  load()
}

async function doRestore(row) {
  try {
    await ElMessageBox.confirm(
      `确定恢复「${row.name}（${row.studentNo}）」的档案吗？恢复后该学生将重新出现在学生档案列表中。`,
      '恢复确认',
      { type: 'warning', confirmButtonText: '恢复', cancelButtonText: '取消' }
    )
  } catch {
    return
  }
  const res = await recycleApi.restore(row.id)
  const warnings = res.data || []
  if (warnings.length) {
    ElMessageBox.alert(warnings.join('\n'), '已恢复，但有需要注意的地方', {
      confirmButtonText: '知道了',
      type: 'warning'
    })
  } else {
    ElMessage.success('已恢复')
  }
  load()
}

async function doPurge(row) {
  try {
    await ElMessageBox.confirm(
      `「${row.name}（${row.studentNo}）」的档案将被永久删除，包括其职务任职与学籍异动记录，且无法恢复。\n\n请确认这是你要的结果。`,
      '彻底删除',
      {
        type: 'error',
        confirmButtonText: '确认彻底删除',
        cancelButtonText: '取消',
        dangerouslyUseHTMLString: false
      }
    )
  } catch {
    return
  }
  await recycleApi.purge(row.id)
  ElMessage.success('已彻底删除')
  load()
}

onMounted(load)
</script>

<style scoped>
.tip {
  margin-bottom: 12px;
}
</style>
