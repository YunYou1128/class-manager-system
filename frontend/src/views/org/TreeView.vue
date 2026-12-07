<template>
  <el-row :gutter="16">
    <el-col :xs="24" :md="14">
      <el-card shadow="never" class="page-card">
        <template #header>
          <div class="card-head">
            <span>学院 → 专业 → 班级</span>
            <div class="legend">
              <span class="dot college" /> 学院
              <span class="dot major" /> 专业
              <span class="dot clazz" /> 班级
            </div>
          </div>
        </template>

        <el-tree
          v-loading="loading"
          :data="colleges"
          :props="{ label: 'label', children: 'children' }"
          node-key="key"
          default-expand-all
          :expand-on-click-node="false"
          @node-click="onNodeClick"
        >
          <template #default="{ data }">
            <span class="node">
              <span class="node-label" :class="data.type">{{ data.label }}</span>
              <el-tag
                v-if="data.type === 'clazz'"
                size="small"
                effect="plain"
                :type="data.count > 0 ? 'primary' : 'info'"
              >
                {{ data.count }} 人
              </el-tag>
              <span v-else-if="data.type === 'college' || data.type === 'major'" class="muted">
                {{ data.children.length }} 个{{ data.type === 'college' ? '专业' : '班' }}
              </span>
            </span>
          </template>
        </el-tree>
      </el-card>
    </el-col>

    <el-col :xs="24" :md="10">
      <el-card shadow="never" class="page-card">
        <template #header>
          <div class="card-head">
            <span>宿舍（楼栋 → 房间）</span>
            <span class="muted">舍长按宿舍授权，可跨班</span>
          </div>
        </template>

        <el-tree
          v-loading="loading"
          :data="dorms"
          :props="{ label: 'label', children: 'children' }"
          node-key="key"
          default-expand-all
          :expand-on-click-node="false"
        >
          <template #default="{ data }">
            <span class="node">
              <span class="node-label" :class="data.type">{{ data.label }}</span>
              <el-tag v-if="data.type === 'dorm'" size="small" effect="plain" :type="data.count > 0 ? 'success' : 'info'">
                {{ data.count }} 人
              </el-tag>
              <span v-else class="muted">{{ data.children.length }} 间</span>
            </span>
          </template>
        </el-tree>
      </el-card>
    </el-col>
  </el-row>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { orgApi } from '../../api/org'

const router = useRouter()
const loading = ref(false)
const colleges = ref([])
const dorms = ref([])

/** 给每个节点补一个唯一 key（楼栋节点没有 id） */
function withKey(nodes, prefix) {
  return (nodes || []).map((n) => ({
    ...n,
    key: n.id != null ? `${prefix}-${n.id}` : `${prefix}-label-${n.label}`,
    children: withKey(n.children, prefix)
  }))
}

async function load() {
  loading.value = true
  try {
    const res = await orgApi.tree()
    colleges.value = withKey(res.data.colleges, 'c')
    dorms.value = withKey(res.data.dorms, 'd')
  } finally {
    loading.value = false
  }
}

function onNodeClick(data) {
  if (data.type === 'college') router.push('/org/college')
  else if (data.type === 'major') router.push('/org/major')
  else if (data.type === 'clazz') router.push('/org/clazz')
}

onMounted(load)
</script>

<style scoped>
.card-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 14px;
  font-weight: 600;
}
.legend {
  font-size: 12px;
  font-weight: 400;
  color: #6b7280;
  display: flex;
  align-items: center;
  gap: 6px;
}
.dot {
  display: inline-block;
  width: 8px;
  height: 8px;
  border-radius: 50%;
  margin-right: 2px;
}
.dot.college {
  background: #5b8cff;
}
.dot.major {
  background: #2dd4bf;
}
.dot.clazz {
  background: #9ca3af;
}
.node {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13.5px;
}
.node-label.college {
  font-weight: 600;
  color: #1f2430;
}
.node-label.major {
  color: #0f766e;
}
.node-label.dorm {
  color: #374151;
}
</style>
