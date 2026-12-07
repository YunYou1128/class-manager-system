<template>
  <el-card v-loading="loading" shadow="never" class="page-card">
    <template #header>
      <div class="head">
        <span>{{ isEdit ? '编辑学生档案' : '新增学生档案' }}</span>
        <div>
          <el-button @click="back">返回列表</el-button>
          <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
        </div>
      </div>
    </template>

    <el-alert
      v-if="!canEditBasic"
      type="info"
      :closable="false"
      show-icon
      class="tip"
      title="你当前的身份只能修改「联系方式」与「紧急联系人」；学号、姓名、身份证、学籍、班级、宿舍等字段为只读，如需变更请联系辅导员。"
    />

    <el-form ref="formRef" :model="form" :rules="rules" label-width="110px" class="form">
      <div class="section-title">基础信息<span v-if="!canEditBasic" class="ro">只读</span></div>
      <el-row :gutter="18">
        <el-col :xs="24" :md="12">
          <el-form-item label="学号" prop="studentNo">
            <el-input v-model="form.studentNo" maxlength="20" :disabled="!canEditBasic" placeholder="学号全库唯一" />
          </el-form-item>
        </el-col>
        <el-col :xs="24" :md="12">
          <el-form-item label="姓名" prop="name">
            <el-input v-model="form.name" maxlength="50" :disabled="!canEditBasic" />
          </el-form-item>
        </el-col>
        <el-col :xs="24" :md="12">
          <el-form-item label="身份证号" prop="idCard">
            <el-input
              v-model="form.idCard"
              maxlength="18"
              :disabled="!canEditBasic"
              :placeholder="idCardHint"
              @blur="onIdCardBlur"
            />
            <div v-if="idCardNotice" class="hint">{{ idCardNotice }}</div>
          </el-form-item>
        </el-col>
        <el-col :xs="24" :md="12">
          <el-form-item label="性别" prop="gender">
            <el-select v-model="form.gender" :disabled="!canEditBasic" style="width: 100%">
              <el-option v-for="g in GENDER_OPTIONS" :key="g.value" :label="g.label" :value="g.value" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :xs="24" :md="12">
          <el-form-item label="出生日期" prop="birthday">
            <el-date-picker
              v-model="form.birthday"
              type="date"
              value-format="YYYY-MM-DD"
              :disabled="!canEditBasic"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
        <el-col :xs="24" :md="12">
          <el-form-item label="民族" prop="nation">
            <el-input v-model="form.nation" maxlength="20" :disabled="!canEditBasic" />
          </el-form-item>
        </el-col>
        <el-col :xs="24" :md="12">
          <el-form-item label="政治面貌" prop="politics">
            <el-select v-model="form.politics" clearable :disabled="!canEditBasic" style="width: 100%">
              <el-option v-for="p in POLITICS" :key="p" :label="p" :value="p" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :xs="24" :md="12">
          <el-form-item label="籍贯" prop="nativePlace">
            <el-input v-model="form.nativePlace" maxlength="100" :disabled="!canEditBasic" placeholder="如 浙江杭州" />
          </el-form-item>
        </el-col>
      </el-row>

      <div class="section-title">学籍信息<span v-if="!canEditBasic" class="ro">只读</span></div>
      <el-row :gutter="18">
        <el-col :xs="24" :md="12">
          <el-form-item label="学院" prop="collegeId">
            <el-select v-model="form.collegeId" :disabled="!canEditBasic" style="width: 100%" @change="onCollegeChange">
              <el-option v-for="c in colleges" :key="c.id" :label="c.name" :value="c.id" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :xs="24" :md="12">
          <el-form-item label="专业" prop="majorId">
            <el-select v-model="form.majorId" :disabled="!canEditBasic" style="width: 100%" @change="onMajorChange">
              <el-option v-for="m in majors" :key="m.id" :label="m.name" :value="m.id" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :xs="24" :md="12">
          <el-form-item label="班级" prop="clazzId">
            <el-select
              v-model="form.clazzId"
              clearable
              :disabled="!canEditBasic"
              placeholder="大类招生可留空"
              style="width: 100%"
            >
              <el-option v-for="c in clazzes" :key="c.id" :label="c.name" :value="c.id" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :xs="24" :md="12">
          <el-form-item label="宿舍" prop="dormId">
            <el-select v-model="form.dormId" clearable :disabled="!canEditBasic" placeholder="走读可留空" style="width: 100%">
              <el-option v-for="d in dorms" :key="d.id" :label="`${d.building}-${d.roomNo}`" :value="d.id" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :xs="24" :md="12">
          <el-form-item label="入学日期" prop="enrollDate">
            <el-date-picker
              v-model="form.enrollDate"
              type="date"
              value-format="YYYY-MM-DD"
              :disabled="!canEditBasic"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
        <el-col :xs="24" :md="12">
          <el-form-item label="预计毕业" prop="expectGradDate">
            <el-date-picker
              v-model="form.expectGradDate"
              type="date"
              value-format="YYYY-MM-DD"
              :disabled="!canEditBasic"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
        <el-col :xs="24" :md="12">
          <el-form-item label="学籍状态" prop="status">
            <el-select v-model="form.status" :disabled="!canEditBasic" style="width: 100%">
              <el-option v-for="s in STATUS_OPTIONS" :key="s.value" :label="s.label" :value="s.value" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :xs="24" :md="12">
          <el-form-item label="生源地" prop="sourcePlace">
            <el-input v-model="form.sourcePlace" maxlength="100" :disabled="!canEditBasic" placeholder="如 浙江温州" />
          </el-form-item>
        </el-col>
      </el-row>

      <div class="section-title">联系方式<span class="editable">可修改</span></div>
      <el-row :gutter="18">
        <el-col :xs="24" :md="12">
          <el-form-item label="本人手机" prop="phone">
            <el-input v-model="form.phone" maxlength="11" />
          </el-form-item>
        </el-col>
        <el-col :xs="24" :md="12">
          <el-form-item label="邮箱" prop="email">
            <el-input v-model="form.email" maxlength="100" />
          </el-form-item>
        </el-col>
        <el-col :xs="24" :md="24">
          <el-form-item label="家庭住址" prop="address">
            <el-input v-model="form.address" maxlength="255" />
          </el-form-item>
        </el-col>
      </el-row>

      <div class="section-title">紧急联系人<span class="editable">可修改</span></div>
      <el-row :gutter="18">
        <el-col :xs="24" :md="8">
          <el-form-item label="姓名" prop="emergencyName">
            <el-input v-model="form.emergencyName" maxlength="50" />
          </el-form-item>
        </el-col>
        <el-col :xs="24" :md="8">
          <el-form-item label="关系" prop="emergencyRelation">
            <el-select v-model="form.emergencyRelation" clearable style="width: 100%">
              <el-option v-for="r in RELATIONS" :key="r" :label="r" :value="r" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :xs="24" :md="8">
          <el-form-item label="电话" prop="emergencyPhone">
            <el-input v-model="form.emergencyPhone" maxlength="20" />
          </el-form-item>
        </el-col>
      </el-row>

      <div class="section-title">其他</div>
      <el-form-item label="备注" prop="remark">
        <el-input
          v-model="form.remark"
          type="textarea"
          :rows="3"
          maxlength="500"
          show-word-limit
          :disabled="!canEditBasic"
        />
      </el-form-item>
    </el-form>
  </el-card>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { studentApi, STATUS_OPTIONS, GENDER_OPTIONS } from '../../api/student'
import { collegeApi, majorApi, clazzApi, dormApi } from '../../api/org'
import { isValidIdCard, birthdayFromIdCard, genderFromIdCard } from '../../utils/idcard'
import { useUserStore } from '../../stores/user'

const route = useRoute()
const router = useRouter()
const store = useUserStore()

const POLITICS = ['群众', '共青团员', '中共预备党员', '中共党员']
const RELATIONS = ['父亲', '母亲', '配偶', '兄弟姐妹', '其他']

const isEdit = computed(() => !!route.params.id && route.params.id !== 'new' && route.path.endsWith('/edit'))
const studentId = computed(() => (isEdit.value ? Number(route.params.id) : null))

/** 只有管理员与辅导员能改学籍类字段；班委/舍长只能改联系方式（与后端 assertFieldPermission 对齐） */
const canEditBasic = computed(() => store.roles.includes('admin') || store.roles.includes('counselor'))

const loading = ref(false)
const saving = ref(false)
const formRef = ref()

const colleges = ref([])
const majors = ref([])
const clazzes = ref([])
const dorms = ref([])

const emptyForm = () => ({
  id: null, studentNo: '', name: '', idCard: '', gender: 0, birthday: null,
  nation: '汉族', politics: null, nativePlace: null,
  collegeId: null, majorId: null, clazzId: null, dormId: null,
  enrollDate: null, expectGradDate: null, status: 1, sourcePlace: null,
  phone: null, email: null, address: null,
  emergencyName: null, emergencyRelation: null, emergencyPhone: null,
  photoUrl: null, remark: null
})
const form = reactive(emptyForm())

const maskedIdCard = ref('')
const idCardHint = computed(() =>
  maskedIdCard.value ? `已采集：${maskedIdCard.value}（不修改请留空）` : '可留空'
)
const idCardNotice = ref('')

const rules = {
  studentNo: [{ required: true, message: '请输入学号', trigger: 'blur' }],
  name: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  collegeId: [{ required: true, message: '请选择学院', trigger: 'change' }],
  majorId: [{ required: true, message: '请选择专业', trigger: 'change' }],
  enrollDate: [{ required: true, message: '请选择入学日期', trigger: 'change' }],
  idCard: [{
    validator(rule, value, cb) {
      if (!value) return cb()
      if (!isValidIdCard(value)) return cb(new Error('身份证号校验位不正确'))
      cb()
    },
    trigger: 'blur'
  }],
  phone: [{ pattern: /^$|^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }]
}

function onIdCardBlur() {
  const v = (form.idCard || '').trim().toUpperCase()
  form.idCard = v
  if (!v) {
    idCardNotice.value = ''
    return
  }
  if (!isValidIdCard(v)) {
    idCardNotice.value = '校验位不正确，请核对'
    return
  }
  const b = birthdayFromIdCard(v)
  const g = genderFromIdCard(v)
  if (b && !form.birthday) form.birthday = b
  if (g && (form.gender === 0 || form.gender == null)) form.gender = g
  idCardNotice.value = b ? `已按身份证填入生日 ${b}、性别 ${g === 1 ? '男' : '女'}` : ''
}

async function onCollegeChange() {
  form.majorId = null
  form.clazzId = null
  majors.value = []
  clazzes.value = []
  if (form.collegeId) {
    const res = await majorApi.options(form.collegeId)
    majors.value = res.data
  }
}

async function onMajorChange() {
  form.clazzId = null
  clazzes.value = []
  if (form.majorId) {
    const res = await clazzApi.options(form.majorId)
    clazzes.value = res.data
  }
}

async function loadOptions() {
  const [c, d] = await Promise.all([collegeApi.options(), dormApi.options()])
  colleges.value = c.data
  dorms.value = d.data
}

async function loadDetail() {
  loading.value = true
  try {
    const res = await studentApi.detail(studentId.value)
    const s = res.data.student
    Object.assign(form, emptyForm(), {
      ...s,
      // 脱敏的身份证不回填，避免把 **** 写回库里
      idCard: s.idCard && s.idCard.includes('*') ? '' : s.idCard
    })
    maskedIdCard.value = s.idCard && s.idCard.includes('*') ? s.idCard : ''
    if (form.collegeId) {
      const res2 = await majorApi.options(form.collegeId)
      majors.value = res2.data
    }
    if (form.majorId) {
      const res3 = await clazzApi.options(form.majorId)
      clazzes.value = res3.data
    }
  } finally {
    loading.value = false
  }
}

async function submit() {
  await formRef.value.validate()
  saving.value = true
  try {
    const payload = { ...form }
    delete payload.collegeId // 学院只是 UI 辅助
    if (!payload.idCard) payload.idCard = null

    if (isEdit.value) {
      await studentApi.update(studentId.value, payload)
      ElMessage.success('已保存')
    } else {
      await studentApi.create(payload)
      ElMessage.success('已新增')
    }
    back()
  } finally {
    saving.value = false
  }
}

function back() {
  router.push('/student')
}

onMounted(async () => {
  await loadOptions()
  if (isEdit.value) {
    await loadDetail()
  } else if (colleges.value.length === 1) {
    form.collegeId = colleges.value[0].id
    await onCollegeChange()
  }
})
</script>

<style scoped>
.head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 14px;
  font-weight: 600;
}
.tip {
  margin-bottom: 10px;
}
.form {
  max-width: 1000px;
}
.section-title {
  font-size: 13px;
  font-weight: 600;
  color: #0f766e;
  margin: 6px 0 14px;
  padding-left: 8px;
  border-left: 3px solid #2dd4bf;
}
.ro {
  font-weight: 400;
  font-size: 12px;
  color: #9ca3af;
  margin-left: 6px;
}
.editable {
  font-weight: 400;
  font-size: 12px;
  color: #5b8cff;
  margin-left: 6px;
}
.hint {
  font-size: 11.5px;
  color: #9ca3af;
  margin-top: 2px;
  line-height: 1.5;
}
</style>
