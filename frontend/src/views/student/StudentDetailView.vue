<template>
  <div v-loading="loading">
    <el-card shadow="never" class="page-card">
      <template #header>
        <div class="head">
          <div class="title">
            <span class="name">{{ s.name }}</span>
            <span class="no">{{ s.studentNo }}</span>
            <el-tag v-if="s.status" size="small" :type="statusTagType(s.status)">{{ statusLabel(s.status) }}</el-tag>
            <el-tag v-for="p in positionList" :key="p" size="small" type="warning" effect="plain">{{ p }}</el-tag>
          </div>
          <div>
            <el-button @click="back">返回列表</el-button>
            <el-button v-if="canChange" @click="openChange">登记异动</el-button>
            <el-button v-if="canEdit" type="primary" @click="goEdit">编辑</el-button>
          </div>
        </div>
      </template>

      <div class="section-title">基础信息</div>
      <el-descriptions :column="3" border size="small">
        <el-descriptions-item label="姓名">{{ s.name }}</el-descriptions-item>
        <el-descriptions-item label="学号">{{ s.studentNo }}</el-descriptions-item>
        <el-descriptions-item label="性别">{{ genderLabel(s.gender) }}</el-descriptions-item>
        <el-descriptions-item label="出生日期">{{ s.birthday || '—' }}</el-descriptions-item>
        <el-descriptions-item label="民族">{{ s.nation || '—' }}</el-descriptions-item>
        <el-descriptions-item label="政治面貌">{{ s.politics || '—' }}</el-descriptions-item>
        <el-descriptions-item label="籍贯">{{ s.nativePlace || '—' }}</el-descriptions-item>
        <el-descriptions-item label="生源地">{{ s.sourcePlace || '—' }}</el-descriptions-item>
        <el-descriptions-item label="身份证号">
          <span v-if="s.hasIdCard" class="mono">{{ s.idCard }}</span>
          <span v-else class="muted">未采集</span>
        </el-descriptions-item>
      </el-descriptions>

      <div class="section-title">学籍信息</div>
      <el-descriptions :column="3" border size="small">
        <el-descriptions-item label="学院">{{ s.collegeName || '—' }}</el-descriptions-item>
        <el-descriptions-item label="专业">{{ s.majorName || '—' }}</el-descriptions-item>
        <el-descriptions-item label="班级">{{ s.clazzName || '未分班' }}</el-descriptions-item>
        <el-descriptions-item label="宿舍">{{ s.dormName || '走读 / 待分配' }}</el-descriptions-item>
        <el-descriptions-item label="入学日期">{{ s.enrollDate || '—' }}</el-descriptions-item>
        <el-descriptions-item label="预计毕业">{{ s.expectGradDate || '—' }}</el-descriptions-item>
      </el-descriptions>

      <div class="section-title">联系方式</div>
      <el-descriptions :column="3" border size="small">
        <el-descriptions-item label="本人手机">{{ s.phone || '—' }}</el-descriptions-item>
        <el-descriptions-item label="邮箱">{{ s.email || '—' }}</el-descriptions-item>
        <el-descriptions-item label="家庭住址">{{ s.address || '—' }}</el-descriptions-item>
        <el-descriptions-item label="紧急联系人">{{ s.emergencyName || '—' }}</el-descriptions-item>
        <el-descriptions-item label="关系">{{ s.emergencyRelation || '—' }}</el-descriptions-item>
        <el-descriptions-item label="紧急电话">{{ s.emergencyPhone || '—' }}</el-descriptions-item>
      </el-descriptions>

      <div class="section-title">
        职务任职
        <el-button v-if="canAssign" link type="primary" class="sec-action" @click="openAppoint">任命职务</el-button>
      </div>
      <el-table v-if="positions.length" :data="positions" size="small" border class="pos-table">
        <el-table-column prop="positionName" label="职务" width="110" />
        <el-table-column label="作用范围" min-width="200">
          <template #default="{ row }">
            <el-tag size="small" effect="plain" :type="row.scopeType === 1 ? 'primary' : 'warning'">
              {{ row.scopeType === 1 ? '班级级' : '宿舍级' }}
            </el-tag>
            <span class="scope-name">{{ row.scopeName || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="startDate" label="开始日期" width="115" align="center" />
        <el-table-column label="结束日期" width="115" align="center">
          <template #default="{ row }">
            <span v-if="row.endDate">{{ row.endDate }}</span>
            <el-tag v-else size="small" type="success">在任</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="appointedByName" label="任命人" width="110" />
        <el-table-column v-if="canRevoke" label="操作" width="90" align="center">
          <template #default="{ row }">
            <el-button v-if="row.active" link type="danger" @click="doDismiss(row)">免职</el-button>
            <span v-else class="muted">—</span>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-else description="暂无任职记录" :image-size="60" />

      <el-row :gutter="18" class="bottom">
        <el-col :xs="24" :md="12">
          <div class="section-title">学籍异动</div>
          <el-empty v-if="!changes.length" description="暂无异动记录" :image-size="70" />
          <el-timeline v-else>
            <el-timeline-item
              v-for="c in changes"
              :key="c.id"
              :timestamp="c.effectiveDate"
              placement="top"
            >
              <div class="chg-type">{{ changeTypeLabel(c.changeType) }}</div>
              <div class="chg-text">{{ c.reason || '—' }}</div>
              <div class="muted">经办：{{ c.operatorName || '—' }} · {{ c.createdAt }}</div>
            </el-timeline-item>
          </el-timeline>
        </el-col>

        <el-col :xs="24" :md="12">
          <div class="section-title">备注</div>
          <div class="remark">{{ s.remark || '暂无备注' }}</div>
        </el-col>
      </el-row>
    </el-card>

    <el-dialog v-model="changeVisible" title="登记学籍异动" width="580px" @closed="resetChange">
      <el-form ref="cfRef" :model="cf" :rules="cfRules" label-width="100px">
        <el-form-item label="异动类型" prop="changeType">
          <el-select v-model="cf.changeType" style="width: 100%" @change="onTypeChange">
            <el-option v-for="t in changeOptions" :key="t.value" :label="t.label" :value="t.value" />
          </el-select>
        </el-form-item>

        <template v-if="cf.changeType === 1">
          <el-form-item label="转入专业" prop="toMajorId">
            <el-select v-model="cf.toMajorId" style="width: 100%" @change="loadClazzByMajor">
              <el-option v-for="m in majorOptions" :key="m.id" :label="m.name" :value="m.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="转入班级">
            <el-select v-model="cf.toClazzId" clearable placeholder="可留空（未分班）" style="width: 100%">
              <el-option v-for="c in clazzOptions" :key="c.id" :label="c.name" :value="c.id" />
            </el-select>
          </el-form-item>
        </template>

        <el-form-item v-if="cf.changeType === 2" label="转入班级" prop="toClazzId">
          <el-select v-model="cf.toClazzId" style="width: 100%">
            <el-option v-for="c in clazzOptions" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>

        <el-form-item v-if="cf.changeType === 3" label="转入宿舍" prop="toDormId">
          <el-select v-model="cf.toDormId" style="width: 100%">
            <el-option
              v-for="d in dormOptions"
              :key="d.id"
              :label="`${d.building}-${d.roomNo}（${d.occupantCount}/${d.capacity}）`"
              :value="d.id"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="生效日期" prop="effectiveDate">
          <el-date-picker
            v-model="cf.effectiveDate"
            type="date"
            value-format="YYYY-MM-DD"
            :disabled-date="isFuture"
            style="width: 100%"
          />
        </el-form-item>

        <el-form-item label="异动原因" prop="reason">
          <el-input v-model="cf.reason" type="textarea" :rows="3" maxlength="500" show-word-limit />
        </el-form-item>

        <el-alert v-if="endHint" type="warning" :closable="false" show-icon :title="endHint" />
      </el-form>

      <template #footer>
        <el-button @click="changeVisible = false">取消</el-button>
        <el-button type="primary" :loading="changing" @click="submitChange">提交</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="appointVisible" title="任命职务" width="520px" @closed="resetAppoint">
      <el-form ref="apRef" :model="ap" :rules="apRules" label-width="100px">
        <el-form-item label="职务" prop="positionId">
          <el-select v-model="ap.positionId" style="width: 100%">
            <el-option
              v-for="p in positionOptions"
              :key="p.id"
              :label="`${p.name}（${p.scopeType === 1 ? '班级级' : '宿舍级'}）`"
              :value="p.id"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="作用范围">
          <span :class="{ 'text-danger': bindingWarning }">{{ bindingText || '—' }}</span>
        </el-form-item>

        <el-form-item label="开始日期" prop="startDate">
          <el-date-picker
            v-model="ap.startDate"
            type="date"
            value-format="YYYY-MM-DD"
            :disabled-date="isFuture"
            style="width: 100%"
          />
        </el-form-item>

        <el-form-item label="备注" prop="remark">
          <el-input v-model="ap.remark" type="textarea" :rows="2" maxlength="255" />
        </el-form-item>

        <el-alert
          v-if="selectedPos && selectedPos.scopeType === 2"
          type="warning"
          :closable="false"
          show-icon
          title="同一宿舍只能有一位在任舍长；若该宿舍已有舍长，请先免去原舍长。"
        />
      </el-form>

      <template #footer>
        <el-button @click="appointVisible = false">取消</el-button>
        <el-button type="primary" :loading="appointing" @click="submitAppoint">确定任命</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { studentApi, genderLabel, statusLabel, statusTagType } from '../../api/student'
import { majorApi, clazzApi, dormApi } from '../../api/org'
import { positionApi } from '../../api/position'
import { useUserStore } from '../../stores/user'

const route = useRoute()
const router = useRouter()
const store = useUserStore()

const loading = ref(false)
const s = ref({})
const changes = ref([])
const positions = ref([])

const canEdit = computed(() => store.hasPerm('student:update'))
const canChange = computed(() => store.hasPerm('change:record'))
const canAssign = computed(() => store.hasPerm('position:assign'))
const canRevoke = computed(() => store.hasPerm('position:revoke'))

const positionList = computed(() => {
  const t = s.value.positionText
  return t ? t.split(' / ') : []
})

const CHANGE_TYPES = {
  1: '转专业', 2: '转班', 3: '调宿', 4: '休学', 5: '复学',
  6: '退学', 7: '转学', 8: '毕业', 9: '结业', 10: '保留学籍'
}
const changeTypeLabel = (v) => CHANGE_TYPES[v] || v

const changeOptions = Object.entries(CHANGE_TYPES).map(([value, label]) => ({
  value: Number(value),
  label
}))

/* ---------------- 异动登记 ---------------- */
const changeVisible = ref(false)
const changing = ref(false)
const cfRef = ref()
const majorOptions = ref([])
const clazzOptions = ref([])
const dormOptions = ref([])

const cf = reactive({
  changeType: null,
  effectiveDate: null,
  reason: '',
  toMajorId: null,
  toClazzId: null,
  toDormId: null
})

const cfRules = {
  changeType: [{ required: true, message: '请选择异动类型', trigger: 'change' }],
  effectiveDate: [{ required: true, message: '请选择生效日期', trigger: 'change' }],
  toMajorId: [{ required: true, message: '请选择转入专业', trigger: 'change' }],
  toClazzId: [{ required: true, message: '请选择转入班级', trigger: 'change' }],
  toDormId: [{ required: true, message: '请选择转入宿舍', trigger: 'change' }]
}

/** 异动是对已发生事实的登记，不允许选未来日期 */
const isFuture = (date) => date.getTime() > Date.now()

/** 提示职务联动后果 —— 这是用户最容易忽略、后果又最严重的一点 */
const endHint = computed(() => {
  const t = cf.changeType
  if (t === 1 || t === 2) return '提交后将结束该学生的班级级职务（班长/团支书等），班主任职务不受影响。'
  if (t === 3) return '提交后将结束该学生的宿舍级职务（舍长）。'
  if (t === 6 || t === 7 || t === 8 || t === 9) return '提交后将结束该学生的全部在任职务，请谨慎操作。'
  return ''
})

/* ---------------- 职务任命 ---------------- */
const appointVisible = ref(false)
const appointing = ref(false)
const apRef = ref()
const positionOptions = ref([])

const ap = reactive({ positionId: null, startDate: null, remark: '' })
const apRules = {
  positionId: [{ required: true, message: '请选择职务', trigger: 'change' }],
  startDate: [{ required: true, message: '请选择开始日期', trigger: 'change' }]
}

const selectedPos = computed(() => positionOptions.value.find((p) => p.id === ap.positionId))

/** 归属由后端按职务范围推导，这里只是把"会绑到哪儿"提前告诉用户 */
const bindingText = computed(() => {
  const p = selectedPos.value
  if (!p) return ''
  if (p.scopeType === 1) {
    return s.value.clazzName ? `将绑定到班级：${s.value.clazzName}` : '该学生未分班，无法任命班级级职务'
  }
  return s.value.dormName ? `将绑定到宿舍：${s.value.dormName}` : '该学生无宿舍，无法任命宿舍级职务'
})

const bindingWarning = computed(() => {
  const p = selectedPos.value
  if (!p) return false
  return p.scopeType === 1 ? !s.value.clazzName : !s.value.dormName
})

async function loadPositions() {
  try {
    const res = await positionApi.byStudent(route.params.id)
    positions.value = res.data || []
  } catch {
    positions.value = []
  }
}

async function openAppoint() {
  resetAppoint()
  appointVisible.value = true
  if (!positionOptions.value.length) {
    const res = await positionApi.list()
    positionOptions.value = res.data || []
  }
}

function resetAppoint() {
  Object.assign(ap, { positionId: null, startDate: null, remark: '' })
  apRef.value?.clearValidate()
}

async function submitAppoint() {
  await apRef.value.validate()
  appointing.value = true
  try {
    await positionApi.appoint(route.params.id, { ...ap })
    ElMessage.success('已任命')
    appointVisible.value = false
    await Promise.all([loadPositions(), load()])
  } finally {
    appointing.value = false
  }
}

async function doDismiss(row) {
  try {
    await ElMessageBox.confirm(
      `确定免去「${row.positionName}」吗？免职后该学生立即失去对应的数据权限。`,
      '免职确认',
      { type: 'warning', confirmButtonText: '免职', cancelButtonText: '取消' }
    )
  } catch {
    return
  }
  await positionApi.dismiss(route.params.id, row.id)
  ElMessage.success('已免职')
  await Promise.all([loadPositions(), load()])
}

async function load() {
  loading.value = true
  try {
    const res = await studentApi.detail(route.params.id)
    s.value = res.data.student
    changes.value = res.data.changes || []
  } finally {
    loading.value = false
  }
}

const back = () => router.push('/student')
const goEdit = () => router.push(`/student/${route.params.id}/edit`)

async function openChange() {
  resetChange()
  changeVisible.value = true
  const [m, d] = await Promise.all([majorApi.options(), dormApi.options()])
  majorOptions.value = m.data
  dormOptions.value = d.data
}

async function loadClazzByMajor() {
  cf.toClazzId = null
  clazzOptions.value = []
  if (!cf.toMajorId) return
  const res = await clazzApi.options(cf.toMajorId)
  clazzOptions.value = res.data
}

async function onTypeChange() {
  cf.toMajorId = null
  cf.toClazzId = null
  cf.toDormId = null
  clazzOptions.value = []
  // 转班只能在本专业内选班级（跨专业必须走转专业）
  if (cf.changeType === 2 && s.value.majorId) {
    const res = await clazzApi.options(s.value.majorId)
    clazzOptions.value = res.data
  }
  cfRef.value?.clearValidate()
}

function resetChange() {
  Object.assign(cf, {
    changeType: null,
    effectiveDate: null,
    reason: '',
    toMajorId: null,
    toClazzId: null,
    toDormId: null
  })
  cfRef.value?.clearValidate()
}

async function submitChange() {
  await cfRef.value.validate()
  changing.value = true
  try {
    await studentApi.recordChange(route.params.id, { ...cf })
    ElMessage.success('异动已登记')
    changeVisible.value = false
    await load()
  } finally {
    changing.value = false
  }
}

onMounted(async () => {
  await load()
  await loadPositions()
})
</script>

<style scoped>
.head {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.title {
  display: flex;
  align-items: center;
  gap: 10px;
}
.name {
  font-size: 16px;
  font-weight: 600;
  color: #1f2430;
}
.no {
  font-family: Consolas, monospace;
  font-size: 13px;
  color: #6b7280;
}
.section-title {
  font-size: 13px;
  font-weight: 600;
  color: #0f766e;
  margin: 18px 0 10px;
  padding-left: 8px;
  border-left: 3px solid #2dd4bf;
}
.bottom {
  margin-top: 6px;
}
.remark {
  font-size: 13px;
  color: #4b5563;
  line-height: 1.7;
  background: #f9fafb;
  border: 1px solid #eef0f4;
  border-radius: 8px;
  padding: 12px 14px;
  min-height: 76px;
}
.mono {
  font-family: Consolas, monospace;
}
.chg-type {
  font-size: 13px;
  font-weight: 600;
  color: #1f2430;
}
.chg-text {
  font-size: 13px;
  color: #4b5563;
}
.sec-action {
  margin-left: 10px;
  font-weight: 400;
  font-size: 12px;
}
.pos-table {
  margin-bottom: 4px;
}
.scope-name {
  margin-left: 8px;
  color: #4b5563;
}
.text-danger {
  color: #e6a23c;
}
</style>
