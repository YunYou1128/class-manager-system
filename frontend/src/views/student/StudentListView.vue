<template>
  <el-card shadow="never" class="page-card">
    <div class="toolbar">
      <el-select v-model="query.collegeId" placeholder="全部学院" clearable style="width: 190px" @change="onCollegeChange">
        <el-option v-for="c in colleges" :key="c.id" :label="c.name" :value="c.id" />
      </el-select>
      <el-select v-model="query.majorId" placeholder="全部专业" clearable style="width: 170px" @change="onMajorChange">
        <el-option v-for="m in majors" :key="m.id" :label="m.name" :value="m.id" />
      </el-select>
      <el-select v-model="query.clazzId" placeholder="全部班级" clearable style="width: 180px" @change="reload">
        <el-option v-for="c in clazzes" :key="c.id" :label="c.name" :value="c.id" />
      </el-select>
      <el-select v-model="query.status" placeholder="学籍状态" clearable style="width: 130px" @change="reload">
        <el-option v-for="s in STATUS_OPTIONS" :key="s.value" :label="s.label" :value="s.value" />
      </el-select>
      <el-input
        v-model="query.keyword"
        placeholder="学号 / 姓名 / 手机"
        clearable
        style="width: 190px"
        @keyup.enter="reload"
        @clear="reload"
      >
        <template #prefix><el-icon><Search /></el-icon></template>
      </el-input>
      <el-button type="primary" plain @click="reload">查询</el-button>
      <div class="spacer" />
      <el-button v-if="can('student:import')" :icon="Upload" @click="importVisible = true">导入</el-button>
      <el-button v-if="can('student:export')" :icon="Download" @click="doExport">导出</el-button>
      <el-button v-if="can('student:create')" type="primary" :icon="Plus" @click="goCreate">新增学生</el-button>
    </div>

    <el-table v-loading="loading" :data="rows" border stripe>
      <el-table-column prop="studentNo" label="学号" width="130" />
      <el-table-column prop="name" label="姓名" width="100" />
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
      <el-table-column label="宿舍" width="140">
        <template #default="{ row }">
          <span v-if="row.dormName">{{ row.dormName }}</span>
          <span v-else class="muted">走读</span>
        </template>
      </el-table-column>
      <el-table-column label="学籍" width="100" align="center">
        <template #default="{ row }">
          <el-tag size="small" :type="statusTagType(row.status)">{{ statusLabel(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="phone" label="手机（脱敏）" width="130" />
      <el-table-column label="身份证" width="165">
        <template #default="{ row }">
          <span v-if="row.hasIdCard" class="mono">{{ row.idCard }}</span>
          <span v-else class="muted">未采集</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="180" fixed="right" align="center">
        <template #default="{ row }">
          <el-button link type="primary" @click="goDetail(row.id)">详情</el-button>
          <el-button v-if="can('student:update')" link type="primary" @click="goEdit(row.id)">编辑</el-button>
          <el-button v-if="can('student:delete')" link type="danger" @click="confirmDelete(row)">删除</el-button>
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

  <el-dialog v-model="importVisible" title="批量导入学生" width="640px" @closed="resetImport">
    <el-alert type="info" :closable="false" show-icon class="imp-tip">
      <template #title>
        请先
        <el-link type="primary" :underline="false" @click="downloadTpl">下载导入模板</el-link>
        ，按模板列顺序填写后上传。只要有一行不合格，整批都不会入库。
      </template>
    </el-alert>

    <el-upload
      ref="uploadRef"
      drag
      :auto-upload="false"
      :limit="1"
      accept=".xlsx,.xls"
      :on-change="onFileChange"
      :on-exceed="onExceed"
    >
      <el-icon class="el-icon--upload"><UploadFilled /></el-icon>
      <div class="el-upload__text">把 .xlsx 拖到这里，或<em>点击选择</em></div>
    </el-upload>

    <div v-if="importResult" class="imp-result">
      <el-alert
        :type="importResult.errors.length ? 'error' : 'success'"
        :closable="false"
        show-icon
        :title="importResult.errors.length
          ? `共 ${importResult.total} 行，${importResult.errors.length} 行有问题，本次未写入任何数据`
          : `成功导入 ${importResult.inserted} 条`"
      />
      <el-table
        v-if="importResult.errors.length"
        :data="importResult.errors"
        size="small"
        border
        max-height="240"
        class="err-table"
      >
        <el-table-column prop="row" label="Excel 行号" width="110" align="center" />
        <el-table-column prop="message" label="问题" />
      </el-table>
    </div>

    <template #footer>
      <el-button @click="importVisible = false">关闭</el-button>
      <el-button type="primary" :loading="importing" :disabled="!importFile" @click="doImport">
        开始导入
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search, Upload, Download, UploadFilled } from '@element-plus/icons-vue'
import { studentApi, STATUS_OPTIONS, genderLabel, statusLabel, statusTagType } from '../../api/student'
import { collegeApi, majorApi, clazzApi } from '../../api/org'
import { saveBlob, todayStamp } from '../../utils/download'
import { useUserStore } from '../../stores/user'

const router = useRouter()
const store = useUserStore()
const can = (code) => store.hasPerm(code)

const loading = ref(false)
const rows = ref([])
const total = ref(0)
const colleges = ref([])
const majors = ref([])
const clazzes = ref([])

const query = reactive({
  collegeId: null, majorId: null, clazzId: null,
  status: null, keyword: '', page: 1, pageSize: 10
})

async function load() {
  loading.value = true
  try {
    const res = await studentApi.page({ ...query })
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

async function onCollegeChange() {
  query.majorId = null
  query.clazzId = null
  majors.value = []
  clazzes.value = []
  if (query.collegeId) {
    const res = await majorApi.options(query.collegeId)
    majors.value = res.data
  }
  reload()
}

async function onMajorChange() {
  query.clazzId = null
  clazzes.value = []
  if (query.majorId) {
    const res = await clazzApi.options(query.majorId)
    clazzes.value = res.data
  }
  reload()
}

const goCreate = () => router.push('/student/new')
const goEdit = (id) => router.push(`/student/${id}/edit`)
const goDetail = (id) => router.push(`/student/${id}`)

/* ---------------- Excel ---------------- */
const importVisible = ref(false)
const importing = ref(false)
const importFile = ref(null)
const importResult = ref(null)
const uploadRef = ref()

function onFileChange(file) {
  importFile.value = file.raw
  importResult.value = null
}

function onExceed(files) {
  uploadRef.value?.clearFiles()
  uploadRef.value?.handleStart(files[0])
  importFile.value = files[0]
  importResult.value = null
}

function resetImport() {
  importFile.value = null
  importResult.value = null
  uploadRef.value?.clearFiles()
}

async function doExport() {
  const blob = await studentApi.exportExcel({ ...query })
  // 后端出错时返回的是 JSON，别把它存成 xlsx
  if (blob.type && blob.type.includes('json')) {
    const text = await blob.text()
    try {
      ElMessage.error(JSON.parse(text).message || '导出失败')
    } catch {
      ElMessage.error('导出失败')
    }
    return
  }
  saveBlob(blob, `学生档案_${todayStamp()}.xlsx`)
  ElMessage.success('已开始下载')
}

async function downloadTpl() {
  const blob = await studentApi.downloadTemplate()
  saveBlob(blob, '学生导入模板.xlsx')
}

async function doImport() {
  if (!importFile.value) return
  importing.value = true
  try {
    const res = await studentApi.importExcel(importFile.value)
    importResult.value = res.data
    if (!res.data.errors.length) {
      load()
      uploadRef.value?.clearFiles()
      importFile.value = null
    }
  } finally {
    importing.value = false
  }
}

async function confirmDelete(row) {
  try {
    await ElMessageBox.confirm(
      `确定删除「${row.name}（${row.studentNo}）」的档案吗？删除后可在回收站还原。`,
      '删除确认',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }
    )
  } catch {
    return
  }
  await studentApi.remove(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(async () => {
  const res = await collegeApi.options()
  colleges.value = res.data
  // 只有一个学院时自动选上，减少一次点击
  if (colleges.value.length === 1) {
    query.collegeId = colleges.value[0].id
    await onCollegeChange()
  } else {
    load()
  }
})
</script>

<style scoped>
.mono {
  font-family: Consolas, monospace;
  font-size: 12.5px;
  color: #4b5563;
}
.imp-tip {
  margin-bottom: 12px;
}
.imp-result {
  margin-top: 14px;
}
.err-table {
  margin-top: 10px;
}
</style>
