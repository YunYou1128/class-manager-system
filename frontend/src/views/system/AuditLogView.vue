<template>
  <el-card shadow="never" class="page-card">
    <div class="toolbar">
      <el-input
        v-model="query.keyword"
        placeholder="操作人 / 动作 / 对象"
        clearable
        style="width: 200px"
        @keyup.enter="reload"
        @clear="reload"
      >
        <template #prefix><el-icon><Search /></el-icon></template>
      </el-input>
      <el-select v-model="query.action" placeholder="全部动作" clearable filterable style="width: 190px" @change="reload">
        <el-option v-for="a in actions" :key="a" :label="actionLabel(a)" :value="a" />
      </el-select>
      <el-select v-model="query.result" placeholder="全部结果" clearable style="width: 120px" @change="reload">
        <el-option :value="1" label="成功" />
        <el-option :value="0" label="失败" />
      </el-select>
      <el-date-picker
        v-model="dateRange"
        type="daterange"
        range-separator="至"
        start-placeholder="开始日期"
        end-placeholder="结束日期"
        value-format="YYYY-MM-DD"
        style="width: 260px"
        @change="reload"
      />
      <el-button type="primary" plain @click="reload">查询</el-button>
    </div>

    <el-table v-loading="loading" :data="rows" border stripe>
      <el-table-column type="expand">
        <template #default="{ row }">
          <div class="detail">
            <div class="detail-line">
              <span class="k">对象</span>
              <span>{{ row.targetType || '—' }}<template v-if="row.targetId"> #{{ row.targetId }}</template></span>
            </div>
            <div class="detail-line">
              <span class="k">User-Agent</span>
              <span class="ua">{{ row.userAgent || '—' }}</span>
            </div>
            <pre class="json">{{ prettyDetail(row.detail) }}</pre>
          </div>
        </template>
      </el-table-column>
      <el-table-column prop="createdAt" label="时间" width="170" />
      <el-table-column label="操作人" width="130">
        <template #default="{ row }">
          {{ row.username || '（未登录）' }}
        </template>
      </el-table-column>
      <el-table-column label="动作" min-width="160">
        <template #default="{ row }">
          <span>{{ actionLabel(row.action) }}</span>
          <div class="code">{{ row.action }}</div>
        </template>
      </el-table-column>
      <el-table-column label="对象" width="150">
        <template #default="{ row }">
          <span v-if="row.targetType">{{ row.targetType }}<template v-if="row.targetId"> #{{ row.targetId }}</template></span>
          <span v-else class="muted">—</span>
        </template>
      </el-table-column>
      <el-table-column label="结果" width="90" align="center">
        <template #default="{ row }">
          <el-tag size="small" :type="row.result === 1 ? 'success' : 'danger'">
            {{ row.result === 1 ? '成功' : '失败' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="ip" label="IP" width="130" />
    </el-table>

    <el-pagination
      v-model:current-page="query.page"
      v-model:page-size="query.pageSize"
      class="pager"
      background
      layout="total, sizes, prev, pager, next"
      :page-sizes="[20, 50, 100]"
      :total="total"
      @change="load"
    />
  </el-card>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { Search } from '@element-plus/icons-vue'
import { auditApi, actionLabel, prettyDetail } from '../../api/audit'

const loading = ref(false)
const rows = ref([])
const total = ref(0)
const actions = ref([])
const dateRange = ref(null)

const query = reactive({
  keyword: '',
  action: null,
  result: null,
  page: 1,
  pageSize: 20
})

async function load() {
  loading.value = true
  try {
    const params = { ...query }
    if (dateRange.value?.length === 2) {
      params.startDate = dateRange.value[0]
      params.endDate = dateRange.value[1]
    }
    const res = await auditApi.page(params)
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

onMounted(async () => {
  const res = await auditApi.actions()
  actions.value = res.data || []
  load()
})
</script>

<style scoped>
.code {
  font-family: Consolas, monospace;
  font-size: 11.5px;
  color: #9ca3af;
}
.detail {
  padding: 6px 16px 10px 48px;
  background: #fafbfc;
}
.detail-line {
  display: flex;
  gap: 10px;
  font-size: 12.5px;
  color: #4b5563;
  margin-bottom: 4px;
}
.detail-line .k {
  color: #9ca3af;
  width: 90px;
  flex: 0 0 auto;
}
.ua {
  word-break: break-all;
}
.json {
  margin: 8px 0 0;
  padding: 10px 12px;
  background: #fff;
  border: 1px solid #eef0f4;
  border-radius: 6px;
  font-size: 12px;
  color: #374151;
  max-height: 220px;
  overflow: auto;
}
</style>
