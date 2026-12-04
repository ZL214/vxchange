<template>
  <div>
    <div class="vx-between" style="margin-bottom: 14px">
      <div>
        <h2 class="vx-title">提现审核</h2>
      </div>
      <el-radio-group v-model="status" size="small" @change="load">
        <el-radio-button value="PENDING">待审核</el-radio-button>
        <el-radio-button value="DONE">已打款</el-radio-button>
        <el-radio-button value="REJECTED">已驳回</el-radio-button>
        <el-radio-button value="ALL">全部</el-radio-button>
      </el-radio-group>
    </div>

    <div v-loading="loading" class="list">
      <div v-for="w in list" :key="w.id" class="row">
        <div class="main">
          <div class="vx-row" style="gap: 10px">
            <span class="vx-mono">{{ w.withdrawNo }}</span>
            <span class="vx-tag" :class="wdConf(w.status).type">{{ wdConf(w.status).text }}</span>
          </div>
          <div class="vx-tiny vx-dim" style="margin-top: 4px">
            {{ w.accountSnapshot }} · 申请于 {{ dt(w.createdAt) }}
          </div>
          <div v-if="w.handleNote" class="vx-tiny" style="color: var(--danger); margin-top: 4px">
            处理说明：{{ w.handleNote }}
          </div>
        </div>
        <div class="right">
          <b>{{ money(w.amount) }}</b>
          <div v-if="w.status === 'PENDING'" class="ops">
            <el-button size="small" type="primary" @click="approve(w)">通过并打款</el-button>
            <el-button size="small" type="danger" plain @click="openReject(w)">驳回</el-button>
          </div>
        </div>
      </div>
      <div v-if="!loading && list.length === 0" class="vx-empty">没有提现申请</div>
    </div>

    <el-dialog v-model="rejectVisible" title="驳回提现" width="420px">
      <el-input v-model="rejectNote" type="textarea" :rows="3" placeholder="填写驳回原因，卖家会看到，金额将退回其可提现余额" />
      <template #footer>
        <el-button @click="rejectVisible = false">取消</el-button>
        <el-button type="danger" :loading="saving" @click="doReject">确认驳回</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminApi } from '@/api'
import { money, dt, WITHDRAW_STATUS } from '@/utils/format'

const status = ref('PENDING')
const list = ref([])
const loading = ref(false)
const saving = ref(false)
const rejectVisible = ref(false)
const rejectNote = ref('')
const current = ref(null)

function wdConf(s) {
  return WITHDRAW_STATUS[s] || { text: s, type: '' }
}

async function load() {
  loading.value = true
  try {
    list.value = await adminApi.withdrawals(status.value === 'ALL' ? undefined : status.value)
  } finally {
    loading.value = false
  }
}

async function approve(w) {
  await ElMessageBox.confirm(
    `确认给卖家打款 ${money(w.amount)}？到账账户：${w.accountSnapshot}`,
    '通过提现',
    { confirmButtonText: '确认打款' }
  )
  await adminApi.approveWithdraw(w.id)
  ElMessage.success('已通过并标记打款')
  load()
}

function openReject(w) {
  current.value = w
  rejectNote.value = ''
  rejectVisible.value = true
}

async function doReject() {
  if (!rejectNote.value.trim()) {
    ElMessage.warning('请填写驳回原因')
    return
  }
  saving.value = true
  try {
    await adminApi.rejectWithdraw(current.value.id, rejectNote.value)
    ElMessage.success('已驳回，金额退回卖家')
    rejectVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  background: var(--card);
  border: 1px solid var(--line);
  border-radius: var(--r);
  padding: 14px 16px;
}

.right {
  text-align: right;
}

.right b {
  font-family: var(--mono);
  color: var(--acc);
  font-size: 17px;
}

.ops {
  display: flex;
  gap: 6px;
  margin-top: 8px;
}
</style>
