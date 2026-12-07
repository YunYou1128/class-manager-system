<template>
  <el-card shadow="never" class="page-card">
    <div class="toolbar">
      <el-select
        v-model="query.collegeId"
        placeholder="全部学院"
        clearable
        style="width: 200px"
        @change="onCollegeChange"
      >
        <el-option v-for="c in collegeOptions" :key="c.id" :label="c.name" :value="c.id" />
      </el-select>
      <el-select
        v-model="query.majorId"
        placeholder="全部专业"
        clearable
        style="width: 200px"
        @change="reload"
      >
        <el-option v-for="m in filterMajors" :key="m.id" :label="m.name" :value="m.id" />
      </el-select>
      <el-input
        v-model="query.keyword"
        placeholder="搜索班级名称或年级"
        clearable
        style="width: 200px"
        @keyup.enter="reload"
        @clear="reload"
      >
        <template #prefix><el-icon><Search /></el-icon></template>
      </el-input>
      <el-button type="primary" plain @click="reload">查询</el-button>
      <div class="spacer" />
      <el-button v-if="$hasPerm('org:clazz:manage')" type="primary" :icon="Plus" @click="openCreate">新增班级</el-button>
    </div>

    <el-table v-loading="loading" :data="rows" border stripe>
      <el-table-column prop="name" label="班级名称" min-width="160" />
      <el-table-column prop="majorName" label="专业" min-width="140" />
      <el-table-column prop="collegeName" label="学院" min-width="170" />
      <el-table-column prop="grade" label="年级" width="90" align="center" />
      <el-table-column prop="headTeacherName" label="辅导员" width="110" />
      <el-table-column prop="room" label="教室" width="130" />
      <el-table-column prop="expectGradDate" label="预计毕业" width="120" align="center" />
      <el-table-column label="学生数" width="90" align="center">
        <template #default="{ row }">
          <el-tag size="small" effect="plain" :type="row.studentCount > 0 ? 'primary' : 'info'">
            {{ row.studentCount }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="90" align="center">
        <template #default="{ row }">
          <el-tag size="small" :type="row.status === 1 ? 'success' : 'info'">
            {{ row.status === 1 ? '启用' : '停用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column
        v-if="$hasPerm('org:clazz:manage')"
        label="操作"
        width="140"
        fixed="right"
        align="center"
      >
        <template #default="{ row }">
          <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button link type="danger" @click="confirmDelete(row)">删除</el-button>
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

  <el-dialog
    v-model="dialogVisible"
    :title="form.id ? '编辑班级' : '新增班级'"
    width="560px"
    @closed="resetForm"
  >
    <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
      <el-form-item label="所属学院" prop="collegeId">
        <el-select v-model="form.collegeId" placeholder="请选择学院" style="width: 100%" @change="onFormCollegeChange">
          <el-option v-for="c in collegeOptions" :key="c.id" :label="c.name" :value="c.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="所属专业" prop="majorId">
        <el-select v-model="form.majorId" placeholder="请先选学院" style="width: 100%" @change="onMajorChange">
          <el-option v-for="m in formMajors" :key="m.id" :label="m.name" :value="m.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="班级名称" prop="name">
        <el-input v-model="form.name" placeholder="如 软件工程2401班" maxlength="50" />
      </el-form-item>
      <el-form-item label="年级" prop="grade">
        <el-input v-model="form.grade" placeholder="如 2024" maxlength="20" />
      </el-form-item>
      <el-form-item label="入学年份" prop="enrollYear">
        <el-input-number v-model="form.enrollYear" :min="1990" :max="2100" @change="autoGradDate" />
        <span class="muted" style="margin-left: 8px">预计毕业会按学制自动推算，可手改</span>
      </el-form-item>
      <el-form-item label="预计毕业" prop="expectGradDate">
        <el-date-picker
          v-model="form.expectGradDate"
          type="date"
          value-format="YYYY-MM-DD"
          placeholder="选择日期"
          style="width: 100%"
        />
      </el-form-item>
      <el-form-item label="辅导员" prop="headTeacherId">
        <el-select v-model="form.headTeacherId" placeholder="选填" clearable style="width: 100%">
          <el-option v-for="t in teachers" :key="t.id" :label="t.label" :value="t.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="教室" prop="room">
        <el-input v-model="form.room" placeholder="选填，如 教学楼A-305" maxlength="50" />
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-radio-group v-model="form.status">
          <el-radio :value="1">启用</el-radio>
          <el-radio :value="0">停用</el-radio>
        </el-radio-group>
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="dialogVisible = false">取消</el-button>
      <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search } from '@element-plus/icons-vue'
import { clazzApi, collegeApi, majorApi, orgApi } from '../../api/org'

const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const total = ref(0)

const collegeOptions = ref([])
const allMajors = ref([])
const teachers = ref([])

const query = reactive({ collegeId: null, majorId: null, keyword: '', page: 1, pageSize: 10 })

const filterMajors = computed(() =>
  query.collegeId ? allMajors.value.filter((m) => m.collegeId === query.collegeId) : allMajors.value
)

const dialogVisible = ref(false)
const formRef = ref()
const emptyForm = () => ({
  id: null, collegeId: null, majorId: null, name: '', grade: '',
  enrollYear: new Date().getFullYear(), expectGradDate: null,
  headTeacherId: null, room: '', status: 1
})
const form = reactive(emptyForm())

const formMajors = computed(() =>
  form.collegeId ? allMajors.value.filter((m) => m.collegeId === form.collegeId) : allMajors.value
)

const rules = {
  collegeId: [{ required: true, message: '请选择学院', trigger: 'change' }],
  majorId: [{ required: true, message: '请选择专业', trigger: 'change' }],
  name: [{ required: true, message: '请输入班级名称', trigger: 'blur' }],
  grade: [{ required: true, message: '请输入年级', trigger: 'blur' }],
  enrollYear: [{ required: true, message: '请输入入学年份', trigger: 'blur' }]
}

async function load() {
  loading.value = true
  try {
    const res = await clazzApi.page({ ...query })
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

function onCollegeChange() {
  query.majorId = null
  reload()
}

function onFormCollegeChange() {
  form.majorId = null
}

function onMajorChange() {
  autoGradDate()
}

/** 按「入学年份 + 专业学制」推算预计毕业（6 月 30 日） */
function autoGradDate() {
  if (!form.enrollYear || !form.majorId) return
  const m = allMajors.value.find((x) => x.id === form.majorId)
  if (!m?.durationYears) return
  form.expectGradDate = `${form.enrollYear + m.durationYears}-06-30`
}

function openCreate() {
  Object.assign(form, emptyForm())
  if (query.collegeId) form.collegeId = query.collegeId
  if (query.majorId) form.majorId = query.majorId
  dialogVisible.value = true
}

function openEdit(row) {
  Object.assign(form, emptyForm(), row)
  const m = allMajors.value.find((x) => x.id === row.majorId)
  form.collegeId = m ? m.collegeId : null
  dialogVisible.value = true
}

function resetForm() {
  formRef.value?.clearValidate()
  Object.assign(form, emptyForm())
}

async function submit() {
  await formRef.value.validate()
  saving.value = true
  try {
    const payload = { ...form }
    delete payload.collegeId // 学院只是 UI 辅助，不入库
    if (payload.expectGradDate === '') payload.expectGradDate = null
    if (form.id) {
      await clazzApi.update(form.id, payload)
      ElMessage.success('已保存')
    } else {
      await clazzApi.create(payload)
      ElMessage.success('已新增')
    }
    dialogVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function confirmDelete(row) {
  try {
    await ElMessageBox.confirm(
      `确定删除班级「${row.name}」吗？若其下仍有学生将无法删除。`,
      '删除确认',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }
    )
  } catch {
    return
  }
  await clazzApi.remove(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(async () => {
  const [c, m, t] = await Promise.all([collegeApi.options(), majorApi.options(), orgApi.teachers()])
  collegeOptions.value = c.data
  allMajors.value = m.data
  teachers.value = t.data
  load()
})
</script>
