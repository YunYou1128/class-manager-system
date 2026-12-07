<template>
  <el-card shadow="never" class="page-card">
    <div class="toolbar">
      <el-input
        v-model="query.keyword"
        placeholder="搜索标题或内容"
        clearable
        style="width: 220px"
        @keyup.enter="reload"
        @clear="reload"
      >
        <template #prefix><el-icon><Search /></el-icon></template>
      </el-input>

      <el-select v-model="query.type" placeholder="全部类型" clearable style="width: 130px" @change="reload">
        <el-option v-for="t in TYPE_OPTIONS" :key="t.value" :label="t.label" :value="t.value" />
      </el-select>

      <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 130px" @change="reload">
        <el-option v-for="s in AFFAIR_STATUS_OPTIONS" :key="s.value" :label="s.label" :value="s.value" />
      </el-select>

      <el-button type="primary" plain @click="reload">查询</el-button>

      <div class="spacer" />

      <el-button type="primary" :icon="Plus" @click="openCreate">发布事务</el-button>
    </div>

    <el-table v-loading="loading" :data="rows" border stripe>
      <el-table-column prop="title" label="标题" min-width="220" show-overflow-tooltip />
      <el-table-column label="类型" width="90" align="center">
        <template #default="{ row }">
          <el-tag size="small" effect="plain" :type="typeTagType(row.type)">
            {{ typeLabel(row.type) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="90" align="center">
        <template #default="{ row }">
          <el-tag size="small" :type="affairStatusTagType(row.status)">
            {{ affairStatusLabel(row.status) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="publisherName" label="发布人" width="110" />
      <el-table-column label="归属班级" width="160">
        <template #default="{ row }">
          <span :class="{ muted: !row.clazzName }">{{ row.clazzName || '全学院' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="发布时间" width="150" align="center">
        <template #default="{ row }">{{ fmtTime(row.createdAt) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="130" fixed="right" align="center">
        <template #default="{ row }">
          <el-button link type="primary" :disabled="!canManage(row)" @click="openEdit(row)">编辑</el-button>
          <el-button link type="danger" :disabled="!canManage(row)" @click="confirmDelete(row)">删除</el-button>
        </template>
      </el-table-column>
      <template #empty>
        <el-empty description="暂无事务，点击右上角「发布事务」创建" :image-size="80" />
      </template>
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
    :title="form.id ? '编辑事务' : '发布事务'"
    width="600px"
    @closed="resetForm"
  >
    <el-alert v-if="backendErrors.length" type="error" :closable="false" style="margin-bottom: 14px">
      <div v-for="(msg, i) in backendErrors" :key="i">{{ msg }}</div>
    </el-alert>

    <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
      <el-form-item label="标题" prop="title">
        <el-input v-model="form.title" placeholder="如 校运会报名开始" maxlength="100" show-word-limit />
      </el-form-item>

      <el-form-item label="类型" prop="type">
        <el-radio-group v-model="form.type">
          <el-radio v-for="t in TYPE_OPTIONS" :key="t.value" :value="t.value">{{ t.label }}</el-radio>
        </el-radio-group>
      </el-form-item>

      <el-form-item label="状态" prop="status">
        <el-radio-group v-model="form.status">
          <el-radio v-for="s in AFFAIR_STATUS_OPTIONS" :key="s.value" :value="s.value">{{ s.label }}</el-radio>
        </el-radio-group>
      </el-form-item>

      <el-form-item v-if="canPickClazz" label="归属班级">
        <el-select v-model="form.clazzId" placeholder="不选表示面向全学院" clearable style="width: 100%">
          <el-option v-for="c in clazzOptions" :key="c.id" :label="c.name" :value="c.id" />
        </el-select>
      </el-form-item>
      <el-form-item v-else label="归属班级">
        <span class="muted">默认发布到你所在的班级，无需选择</span>
      </el-form-item>

      <el-form-item label="内容" prop="description">
        <el-input
          v-model="form.description"
          type="textarea"
          :rows="5"
          maxlength="5000"
          show-word-limit
          placeholder="填写事务的详细说明"
        />
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button @click="dialogVisible = false">取消</el-button>
      <el-button type="primary" :loading="saving" :disabled="saving" @click="submit">
        {{ form.id ? '保存' : '发布' }}
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search } from '@element-plus/icons-vue'
import {
  AFFAIR_STATUS_OPTIONS,
  TYPE_OPTIONS,
  affairApi,
  affairStatusLabel,
  affairStatusTagType,
  fmtTime,
  typeLabel,
  typeTagType
} from '../../api/affair'
import { clazzApi } from '../../api/org'
import { useUserStore } from '../../stores/user'

const store = useUserStore()

const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const total = ref(0)
const clazzOptions = ref([])

const query = reactive({ keyword: '', type: null, status: null, page: 1, pageSize: 10 })

/** 只有能读班级字典的身份才需要选班级；其余按「发布人所在班级」自动落库 */
const canPickClazz = computed(() => store.hasPerm('org:clazz:read'))

/** 未发布的记录只有本人和管理员能改删，按钮提前置灰，避免用户白点后吃 403 */
function canManage(row) {
  return store.roles.includes('admin') || row.publisherId === store.user?.id
}

const dialogVisible = ref(false)
const formRef = ref()
const backendErrors = ref([])

const emptyForm = () => ({
  id: null,
  title: '',
  type: 'NOTICE',
  status: 'PUBLISHED',
  clazzId: null,
  description: ''
})
const form = reactive(emptyForm())

const rules = {
  title: [
    { required: true, message: '请输入标题', trigger: 'blur' },
    { max: 100, message: '标题不能超过 100 个字符', trigger: 'blur' }
  ],
  type: [{ required: true, message: '请选择类型', trigger: 'change' }]
}

const FIELD_LABELS = {
  title: '标题',
  description: '内容',
  type: '类型',
  status: '状态',
  clazzId: '归属班级'
}

async function load() {
  loading.value = true
  try {
    const res = await affairApi.page({ ...query })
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
  backendErrors.value = []
  dialogVisible.value = true
}

function openEdit(row) {
  Object.assign(form, emptyForm(), {
    id: row.id,
    title: row.title,
    type: row.type,
    status: row.status,
    // 即使当前身份看不到班级下拉，也要把原值带上，
    // 否则 PUT 会把 clazz_id 写成 null（后端 PUT 是全量覆盖）
    clazzId: row.clazzId,
    description: row.description || ''
  })
  backendErrors.value = []
  dialogVisible.value = true
}

function resetForm() {
  formRef.value?.clearValidate()
  backendErrors.value = []
  Object.assign(form, emptyForm())
}

function buildPayload() {
  return {
    title: form.title.trim(),
    description: form.description?.trim() || null,
    type: form.type,
    status: form.status,
    clazzId: form.clazzId ?? null
  }
}

async function submit() {
  try {
    await formRef.value.validate()
  } catch {
    return
  }

  saving.value = true
  backendErrors.value = []
  try {
    const payload = buildPayload()
    if (form.id) {
      await affairApi.update(form.id, payload)
      ElMessage.success('已保存')
    } else {
      await affairApi.create(payload)
      ElMessage.success('已发布')
    }
    dialogVisible.value = false
    reload()
  } catch (e) {
    // 400 的字段级错误在 data 里，摊到弹窗顶部，比只弹一句「参数校验失败」有用
    const fields = e?.response?.data?.data
    if (fields && typeof fields === 'object') {
      backendErrors.value = Object.entries(fields).map(([k, v]) => `${FIELD_LABELS[k] || k}：${v}`)
    }
    // 其余错误（401/403/500）拦截器已统一提示
  } finally {
    saving.value = false
  }
}

async function confirmDelete(row) {
  try {
    await ElMessageBox.confirm(`确定删除事务「${row.title}」吗？`, '删除确认', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }

  try {
    await affairApi.remove(row.id)
    ElMessage.success('已删除')
    // 删掉当前页最后一条时回退一页，避免停在空白页
    if (rows.value.length === 1 && query.page > 1) {
      query.page -= 1
    }
    load()
  } catch {
    // 403/404 已由拦截器提示
  }
}

onMounted(async () => {
  if (canPickClazz.value) {
    try {
      const res = await clazzApi.options()
      clazzOptions.value = res.data || []
    } catch {
      clazzOptions.value = []
    }
  }
  load()
})
</script>
