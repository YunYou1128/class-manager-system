<template>
  <div v-loading="loading">
    <el-card shadow="never" class="page-card">
      <template #header>
        <div class="head">
          <div class="title">
            <span class="name">{{ s.name || '我的档案' }}</span>
            <span v-if="s.studentNo" class="no">{{ s.studentNo }}</span>
            <el-tag v-if="s.status" size="small" :type="statusTagType(s.status)">{{ statusLabel(s.status) }}</el-tag>
            <el-tag v-for="p in positionList" :key="p" size="small" type="warning" effect="plain">{{ p }}</el-tag>
          </div>
          <span class="muted">本页展示你自己的档案</span>
        </div>
      </template>

      <el-alert
        type="info"
        :closable="false"
        show-icon
        class="tip"
        title="学号、姓名、身份证、学籍、班级、宿舍等信息由辅导员维护；你只能修改下方的联系方式，如需变更其他信息请联系辅导员。"
      />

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

      <div class="section-title">我的联系方式 <span class="editable">可自行修改</span></div>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px" class="form">
        <el-row :gutter="18">
          <el-col :xs="24" :md="8">
            <el-form-item label="本人手机" prop="phone">
              <el-input v-model="form.phone" maxlength="11" placeholder="11 位手机号" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :md="8">
            <el-form-item label="邮箱" prop="email">
              <el-input v-model="form.email" maxlength="100" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :md="8">
            <el-form-item label="家庭住址" prop="address">
              <el-input v-model="form.address" maxlength="255" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :md="8">
            <el-form-item label="紧急联系人" prop="emergencyName">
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
            <el-form-item label="紧急电话" prop="emergencyPhone">
              <el-input v-model="form.emergencyPhone" maxlength="20" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item>
          <el-button type="primary" :loading="saving" @click="save">保存联系方式</el-button>
          <el-button @click="reset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { studentApi, genderLabel, statusLabel, statusTagType } from '../../api/student'

const RELATIONS = ['父亲', '母亲', '配偶', '兄弟姐妹', '其他']

const loading = ref(false)
const saving = ref(false)
const formRef = ref()
const s = ref({})

const emptyForm = () => ({
  phone: '', email: '', address: '',
  emergencyName: '', emergencyRelation: null, emergencyPhone: ''
})
const form = reactive(emptyForm())

const rules = {
  phone: [{ pattern: /^$|^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }],
  emergencyPhone: [
    { pattern: /^$|^1[3-9]\d{9}$|^0\d{2,3}-?\d{7,8}$/, message: '电话格式不正确', trigger: 'blur' }
  ]
}

const positionList = computed(() => {
  const t = s.value.positionText
  return t ? t.split(' / ') : []
})

async function load() {
  loading.value = true
  try {
    const res = await studentApi.me()
    s.value = res.data
    Object.assign(form, {
      phone: res.data.phone || '',
      email: res.data.email || '',
      address: res.data.address || '',
      emergencyName: res.data.emergencyName || '',
      emergencyRelation: res.data.emergencyRelation || null,
      emergencyPhone: res.data.emergencyPhone || ''
    })
  } finally {
    loading.value = false
  }
}

function reset() {
  Object.assign(form, {
    phone: s.value.phone || '',
    email: s.value.email || '',
    address: s.value.address || '',
    emergencyName: s.value.emergencyName || '',
    emergencyRelation: s.value.emergencyRelation || null,
    emergencyPhone: s.value.emergencyPhone || ''
  })
  formRef.value?.clearValidate()
}

async function save() {
  await formRef.value.validate()
  saving.value = true
  try {
    await studentApi.updateMe({ ...form })
    ElMessage.success('联系方式已保存')
    await load()
  } finally {
    saving.value = false
  }
}

onMounted(load)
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
.tip {
  margin-bottom: 6px;
}
.section-title {
  font-size: 13px;
  font-weight: 600;
  color: #0f766e;
  margin: 18px 0 10px;
  padding-left: 8px;
  border-left: 3px solid #2dd4bf;
}
.editable {
  font-weight: 400;
  font-size: 12px;
  color: #5b8cff;
  margin-left: 6px;
}
.form {
  max-width: 1000px;
}
.mono {
  font-family: Consolas, monospace;
}
</style>
