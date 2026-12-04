<template>
  <div>
    <div class="vx-between" style="margin-bottom: 14px">
      <div>
        <h2 class="vx-title">用户管理</h2>
      </div>
      <div class="vx-row">
        <el-input
          v-model="keyword"
          placeholder="搜索昵称 / 账号"
          size="small"
          style="width: 220px"
          clearable
          @keyup.enter="load"
          @clear="load"
        />
        <el-button size="small" @click="load">搜索</el-button>
      </div>
    </div>

    <el-table v-loading="loading" :data="list" size="default">
      <el-table-column label="用户" min-width="180">
        <template #default="{ row }">
          <div class="user">
            <div class="avatar">{{ row.user.nickname.slice(0, 1) }}</div>
            <div>
              <div>{{ row.user.nickname }}</div>
              <div class="vx-tiny vx-dim">@{{ row.user.username }}</div>
            </div>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <span class="vx-tag" :class="statusConf(row.user.status).type">
            {{ statusConf(row.user.status).text }}
          </span>
        </template>
      </el-table-column>
      <el-table-column label="评分 / 成交" width="130">
        <template #default="{ row }">
          <span class="vx-mono">{{ row.user.rating }} 分 · {{ row.user.dealCount }} 单</span>
        </template>
      </el-table-column>
      <el-table-column label="在售商品" width="100">
        <template #default="{ row }">{{ row.productCount }}</template>
      </el-table-column>
      <el-table-column label="余额（可提/冻结）" width="170">
        <template #default="{ row }">
          <span class="vx-mono">
            {{ money(row.wallet?.available) }} / {{ money(row.wallet?.frozen) }}
          </span>
        </template>
      </el-table-column>
      <el-table-column label="注册时间" width="120">
        <template #default="{ row }">{{ dt(row.user.createdAt) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="180" align="right">
        <template #default="{ row }">
          <el-button size="small" link @click="warn(row)">警告</el-button>
          <el-button v-if="row.user.status !== 'BANNED'" size="small" link type="danger" @click="ban(row)">
            封禁
          </el-button>
          <el-button v-else size="small" link type="primary" @click="unban(row)">解封</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div v-if="!loading && list.length === 0" class="vx-empty" style="margin-top: 14px">没有匹配的用户</div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminApi } from '@/api'
import { money, dt } from '@/utils/format'

const list = ref([])
const keyword = ref('')
const loading = ref(false)

function statusConf(s) {
  return {
    NORMAL: { text: '正常', type: 'ok' },
    WARNING: { text: '已警告', type: 'warn' },
    BANNED: { text: '已封禁', type: 'danger' }
  }[s] || { text: s, type: '' }
}

async function load() {
  loading.value = true
  try {
    list.value = await adminApi.users(keyword.value || undefined)
  } finally {
    loading.value = false
  }
}

async function warn(row) {
  const { value } = await ElMessageBox.prompt('填写警告原因，用户会收到站内消息', '警告用户', {
    inputPlaceholder: '例如：账号描述与实际不符，请注意'
  })
  await adminApi.warn(row.user.id, value || '平台警告')
  ElMessage.success('已警告')
  load()
}

async function ban(row) {
  const { value } = await ElMessageBox.prompt(
    '封禁后该用户所有在售商品会被下架，且无法登录。填写原因：',
    '封禁用户',
    { inputPlaceholder: '例如：多次发布来源不明账号', type: 'warning' }
  )
  await adminApi.ban(row.user.id, value || '账号封禁')
  ElMessage.success('已封禁')
  load()
}

async function unban(row) {
  await adminApi.unban(row.user.id)
  ElMessage.success('已解封')
  load()
}

onMounted(load)
</script>

<style scoped>
.user {
  display: flex;
  align-items: center;
  gap: 10px;
}

.avatar {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  background: var(--card-3);
  border: 1px solid var(--line-2);
  display: grid;
  place-items: center;
  color: var(--acc);
  font-size: 13px;
}
</style>
