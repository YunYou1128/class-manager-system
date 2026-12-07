<template>
  <el-card shadow="never" class="page-card">
    <div class="toolbar">
      <el-select
        v-model="query.collegeId"
        placeholder="全部学院"
        clearable
        style="width: 220px"
        @change="reload"
      >
        <el-option v-for="c in collegeOptions" :key="c.id" :label="c.name" :value="c.id" />
      </el-select>
      <el-input
        v-model="query.keyword"
        placeholder="搜索专业名称或编码"
        clearable
        style="width: 220px"
        @keyup.enter="reload"
        @clear="reload"
      >
        <template #prefix><el-icon><Search /></el-icon></template>
      </el-input>
      <el-button type="primary" plain @click="reload">查询</el-button>
      <div class="spacer" />
      <el-button v-if="$hasPerm('org:major:manage')" type="primary" :icon="Plus" @click="openCreate">新增专业</el-button>
    </div>

    <el-table v-loading="loading" :data="rows" border stripe>
      <el-table-column prop="code" label="编码" width="110" />
      <el-table-column prop="name" label="专业名称" min-width="180" />
      <el-table-column prop="collegeName" label="所属学院" min-width="180" />
      <el-table-column label="培养层次" width="110" align="center">
        <template #default="{ row }">
          <el-tag size="small" effect="plain">{{ eduLabel(row.eduLevel) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="学制" width="80" align="center">
        <template #default="{ row }">{{ row.durationYears }} 年</template>
      </el-table-column>
      <el-table-column label="班级数" width="90" align="center">
        <template #default="{ row }">
          <el-tag size="small" effect="plain" :type="row.clazzCount > 0 ? 'primary' : 'info'">
            {{ row.clazzCount }}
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
        v-if="$hasPerm('org:major:manage')"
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
    :title="form.id ? '编辑专业' : '新增专业'"
    width="520px"
    @closed="resetForm"
  >
    <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
      <el-form-item label="所属学院" prop="collegeId">
        <el-select v-model="form.collegeId" placeholder="请选择学院" style="width: 100%">
          <el-option v-for="c in collegeOptions" :key="c.id" :label="c.name" :value="c.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="专业编码" prop="code">
        <el-input v-model="form.code" placeholder="如 SE" maxlength="20" show-word-limit />
      </el-form-item>
      <el-form-item label="专业名称" prop="name">
        <el-input v-model="form.name" placeholder="如 软件工程" maxlength="100" />
      </el-form-item>
      <el-form-item label="培养层次" prop="eduLevel">
        <el-select v-model="form.eduLevel" style="width: 100%">
          <el-option v-for="e in EDU_LEVELS" :key="e.value" :label="e.label" :value="e.value" />
        </el-select>
      </el-form-item>
      <el-form-item label="学制（年）" prop="durationYears">
        <el-input-number v-model="form.durationYears" :min="1" :max="10" />
        <span class="muted" style="margin-left: 8px">用于推算预计毕业年月</span>
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-radio-group v-model="form.status">
          <el-radio :value="1">启用</el-radio>
          <el-radio :value="0">停用</el-radio>
        </el-radio-group>
      </el-form-item>
      <el-form-item label="备注" prop="remark">
        <el-input v-model="form.remark" type="textarea" :rows="2" maxlength="255" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="dialogVisible = false">取消</el-button>
      <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search } from '@element-plus/icons-vue'
import { collegeApi, majorApi, EDU_LEVELS } from '../../api/org'

const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const total = ref(0)
const collegeOptions = ref([])
const query = reactive({ collegeId: null, keyword: '', page: 1, pageSize: 10 })

const dialogVisible = ref(false)
const formRef = ref()
const emptyForm = () => ({
  id: null, collegeId: null, code: '', name: '',
  eduLevel: 1, durationYears: 4, status: 1, remark: ''
})
const form = reactive(emptyForm())

const rules = {
  collegeId: [{ required: true, message: '请选择所属学院', trigger: 'change' }],
  code: [{ required: true, message: '请输入专业编码', trigger: 'blur' }],
  name: [{ required: true, message: '请输入专业名称', trigger: 'blur' }],
  eduLevel: [{ required: true, message: '请选择培养层次', trigger: 'change' }],
  durationYears: [{ required: true, message: '请输入学制', trigger: 'blur' }]
}

const eduLabel = (v) => EDU_LEVELS.find((e) => e.value === v)?.label || v

async function load() {
  loading.value = true
  try {
    const res = await majorApi.page({ ...query })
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

function openCreate() {
  Object.assign(form, emptyForm())
  if (query.collegeId) form.collegeId = query.collegeId
  dialogVisible.value = true
}

function openEdit(row) {
  Object.assign(form, emptyForm(), row)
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
    if (form.id) {
      await majorApi.update(form.id, form)
      ElMessage.success('已保存')
    } else {
      await majorApi.create(form)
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
      `确定删除专业「${row.name}」吗？若其下仍有班级将无法删除。`,
      '删除确认',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }
    )
  } catch {
    return
  }
  await majorApi.remove(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(async () => {
  const res = await collegeApi.options()
  collegeOptions.value = res.data
  load()
})
</script>
