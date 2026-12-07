<template>
  <el-card shadow="never" class="page-card">
    <div class="toolbar">
      <el-input
        v-model="query.keyword"
        placeholder="搜索楼栋或房号"
        clearable
        style="width: 200px"
        @keyup.enter="reload"
        @clear="reload"
      >
        <template #prefix><el-icon><Search /></el-icon></template>
      </el-input>
      <el-select v-model="query.gender" placeholder="性别" clearable style="width: 120px" @change="reload">
        <el-option v-for="g in GENDERS" :key="g.value" :label="g.label" :value="g.value" />
      </el-select>
      <el-select v-model="query.clazzId" placeholder="归属班级" clearable style="width: 200px" @change="reload">
        <el-option v-for="c in clazzOptions" :key="c.id" :label="c.name" :value="c.id" />
      </el-select>
      <el-button type="primary" plain @click="reload">查询</el-button>
      <div class="spacer" />
      <el-button v-if="$hasPerm('org:dorm:manage')" type="primary" :icon="Plus" @click="openCreate">新增宿舍</el-button>
    </div>

    <el-alert
      type="info"
      :closable="false"
      show-icon
      class="tip"
      title="宿舍是独立实体，可跨班混住。舍长的可见范围按宿舍判定，与班级无关。"
    />

    <el-table v-loading="loading" :data="rows" border stripe>
      <el-table-column prop="building" label="楼栋" width="150" />
      <el-table-column prop="roomNo" label="房号" width="100" />
      <el-table-column label="性别" width="90" align="center">
        <template #default="{ row }">
          <el-tag size="small" effect="plain" :type="row.gender === 2 ? 'danger' : (row.gender === 1 ? 'primary' : 'info')">
            {{ genderLabel(row.gender) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="床位" width="80" align="center">
        <template #default="{ row }">{{ row.capacity }}</template>
      </el-table-column>
      <el-table-column label="入住" width="110" align="center">
        <template #default="{ row }">
          <span :class="{ full: row.occupantCount >= row.capacity }">
            {{ row.occupantCount }} / {{ row.capacity }}
          </span>
        </template>
      </el-table-column>
      <el-table-column prop="clazzName" label="主归属班级" min-width="160">
        <template #default="{ row }">
          <span v-if="row.clazzName">{{ row.clazzName }}</span>
          <span v-else class="muted">（混合宿舍）</span>
        </template>
      </el-table-column>
      <el-table-column prop="headName" label="在任舍长" width="120">
        <template #default="{ row }">
          <span v-if="row.headName">{{ row.headName }}</span>
          <span v-else class="muted">未任命</span>
        </template>
      </el-table-column>
      <el-table-column
        v-if="$hasPerm('org:dorm:manage')"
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
    :title="form.id ? '编辑宿舍' : '新增宿舍'"
    width="520px"
    @closed="resetForm"
  >
    <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
      <el-form-item label="楼栋" prop="building">
        <el-input v-model="form.building" placeholder="如 紫荆3号楼" maxlength="50" />
      </el-form-item>
      <el-form-item label="房号" prop="roomNo">
        <el-input v-model="form.roomNo" placeholder="如 412" maxlength="20" />
      </el-form-item>
      <el-form-item label="床位数" prop="capacity">
        <el-input-number v-model="form.capacity" :min="1" :max="20" />
      </el-form-item>
      <el-form-item label="性别" prop="gender">
        <el-radio-group v-model="form.gender">
          <el-radio v-for="g in GENDERS" :key="g.value" :value="g.value">{{ g.label }}</el-radio>
        </el-radio-group>
      </el-form-item>
      <el-form-item label="主归属班级" prop="clazzId">
        <el-select v-model="form.clazzId" placeholder="可留空（混合宿舍）" clearable style="width: 100%">
          <el-option v-for="c in clazzOptions" :key="c.id" :label="c.name" :value="c.id" />
        </el-select>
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
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search } from '@element-plus/icons-vue'
import { clazzApi, dormApi, GENDERS } from '../../api/org'

const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const total = ref(0)
const clazzOptions = ref([])

const query = reactive({ keyword: '', gender: null, clazzId: null, page: 1, pageSize: 10 })

const dialogVisible = ref(false)
const formRef = ref()
const emptyForm = () => ({
  id: null, building: '', roomNo: '', capacity: 4, gender: 0, clazzId: null, status: 1
})
const form = reactive(emptyForm())

const rules = {
  building: [{ required: true, message: '请输入楼栋', trigger: 'blur' }],
  roomNo: [{ required: true, message: '请输入房号', trigger: 'blur' }],
  capacity: [{ required: true, message: '请输入床位数', trigger: 'blur' }]
}

const genderLabel = (v) => GENDERS.find((g) => g.value === v)?.label || v

async function load() {
  loading.value = true
  try {
    const res = await dormApi.page({ ...query })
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
      await dormApi.update(form.id, form)
      ElMessage.success('已保存')
    } else {
      await dormApi.create(form)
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
      `确定删除宿舍「${row.building}-${row.roomNo}」吗？若仍有学生入住将无法删除。`,
      '删除确认',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }
    )
  } catch {
    return
  }
  await dormApi.remove(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(async () => {
  const res = await clazzApi.options()
  clazzOptions.value = res.data
  load()
})
</script>

<style scoped>
.tip {
  margin-bottom: 12px;
}
.full {
  color: #e6a23c;
  font-weight: 600;
}
</style>
