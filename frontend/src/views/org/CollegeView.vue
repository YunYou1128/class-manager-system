<template>
  <el-card shadow="never" class="page-card">
    <div class="toolbar">
      <el-input
        v-model="query.keyword"
        placeholder="搜索学院名称或编码"
        clearable
        style="width: 240px"
        @keyup.enter="reload"
        @clear="reload"
      >
        <template #prefix><el-icon><Search /></el-icon></template>
      </el-input>
      <el-button type="primary" plain @click="reload">查询</el-button>
      <div class="spacer" />
      <el-button v-if="$hasPerm('org:college:manage')" type="primary" :icon="Plus" @click="openCreate">新增学院</el-button>
    </div>

    <el-table v-loading="loading" :data="rows" border stripe size="default">
      <el-table-column prop="code" label="编码" width="120" />
      <el-table-column prop="name" label="学院名称" min-width="200" />
      <el-table-column prop="leader" label="负责人" width="120" />
      <el-table-column label="专业数" width="100" align="center">
        <template #default="{ row }">
          <el-tag size="small" effect="plain" :type="row.majorCount > 0 ? 'primary' : 'info'">
            {{ row.majorCount }}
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
      <el-table-column prop="remark" label="备注" min-width="150" show-overflow-tooltip />
      <el-table-column
        v-if="$hasPerm('org:college:manage')"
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
    :title="form.id ? '编辑学院' : '新增学院'"
    width="480px"
    @closed="resetForm"
  >
    <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
      <el-form-item label="学院编码" prop="code">
        <el-input v-model="form.code" placeholder="如 CST" maxlength="20" show-word-limit />
      </el-form-item>
      <el-form-item label="学院名称" prop="name">
        <el-input v-model="form.name" placeholder="如 计算机与人工智能学院" maxlength="100" />
      </el-form-item>
      <el-form-item label="负责人" prop="leader">
        <el-input v-model="form.leader" placeholder="选填" maxlength="50" />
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
import { collegeApi } from '../../api/org'

const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const total = ref(0)
const query = reactive({ keyword: '', page: 1, pageSize: 10 })

const dialogVisible = ref(false)
const formRef = ref()
const emptyForm = () => ({ id: null, code: '', name: '', leader: '', status: 1, remark: '' })
const form = reactive(emptyForm())

const rules = {
  code: [{ required: true, message: '请输入学院编码', trigger: 'blur' }],
  name: [{ required: true, message: '请输入学院名称', trigger: 'blur' }]
}

async function load() {
  loading.value = true
  try {
    const res = await collegeApi.page({ ...query })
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
      await collegeApi.update(form.id, form)
      ElMessage.success('已保存')
    } else {
      await collegeApi.create(form)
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
      `确定删除学院「${row.name}」吗？若其下仍有专业将无法删除。`,
      '删除确认',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }
    )
  } catch {
    return
  }
  await collegeApi.remove(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(load)
</script>

<style scoped>
.page-card {
  border-radius: 10px;
}
.toolbar {
  display: flex;
  gap: 10px;
  align-items: center;
  margin-bottom: 14px;
}
.spacer {
  flex: 1;
}
.pager {
  margin-top: 14px;
  justify-content: flex-end;
}
</style>
