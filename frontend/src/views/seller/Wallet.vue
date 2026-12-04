<template>
  <div class="vx-page">
    <div class="vx-between" style="margin-bottom: 16px">
      <div>
        <div class="vx-sec">Wallet</div>
        <h1 class="vx-title">我的钱包</h1>
      </div>
      <el-button type="primary" :disabled="wallet.available <= 0" @click="withdrawVisible = true">
        申请提现
      </el-button>
    </div>

    <div v-loading="loading" class="vx-grid vx-grid-4" style="margin-bottom: 16px">
      <div class="vx-stat">
        <div class="vx-stat-val">{{ money(wallet.transiting) }}</div>
        <div class="vx-stat-label">在途（售后期内）</div>
      </div>
      <div class="vx-stat">
        <div class="vx-stat-val acc">{{ money(wallet.available) }}</div>
        <div class="vx-stat-label">可提现</div>
      </div>
      <div class="vx-stat">
        <div class="vx-stat-val">{{ money(wallet.frozen) }}</div>
        <div class="vx-stat-label">冻结（纠纷中）</div>
      </div>
      <div class="vx-stat">
        <div class="vx-stat-val">{{ money(wallet.withdrawing) }}</div>
        <div class="vx-stat-label">提现中</div>
      </div>
    </div>

    <div v-if="wallet.debt > 0" class="debt">
      欠款 {{ money(wallet.debt) }}，后续结算优先抵扣，抵扣完才能提现
    </div>

    <div class="layout">
      <div class="col">
        <div class="vx-card">
          <h3 class="sec-h">提现记录</h3>
          <div v-if="withdrawals.length === 0" class="vx-dim vx-tiny">暂无提现记录</div>
          <div v-for="w in withdrawals" :key="w.id" class="w-row">
            <div>
              <div class="vx-mono" style="font-size: 12.5px">{{ w.withdrawNo }}</div>
              <div class="vx-tiny vx-dim">{{ dt(w.createdAt) }} · {{ w.accountSnapshot }}</div>
            </div>
            <div class="w-right">
              <b>{{ money(w.amount) }}</b>
              <span class="vx-tag" :class="wdConf(w.status).type">{{ wdConf(w.status).text }}</span>
            </div>
          </div>
        </div>

        <div class="vx-card">
          <h3 class="sec-h">资金流水</h3>
          <div v-if="ledgers.length === 0" class="vx-dim vx-tiny">暂无流水</div>
          <div v-for="l in ledgers" :key="l.id" class="l-row">
            <div class="l-main">
              <div class="l-type">
                {{ LEDGER_TYPE[l.type] || l.type }}
                <span v-if="l.orderNo" class="vx-tiny vx-dim">{{ l.orderNo }}</span>
              </div>
              <div class="vx-tiny vx-dim">{{ l.note }} · {{ dt(l.createdAt) }}</div>
            </div>
            <div class="l-amount" :class="l.direction === 'IN' ? 'in' : 'out'">
              {{ l.direction === 'IN' ? '+' : l.direction === 'OUT' ? '-' : '冻' }}{{ money(l.amount) }}
            </div>
          </div>
        </div>
      </div>

      <div class="col">
        <div class="vx-card">
          <div class="vx-between" style="margin-bottom: 12px">
            <h3 class="sec-h" style="margin: 0">收款账户</h3>
            <el-button size="small" @click="accountVisible = true">添加</el-button>
          </div>
          <div v-if="accounts.length === 0" class="vx-dim vx-tiny">
            还没有收款账户，提现前请先添加
          </div>
          <div v-for="a in accounts" :key="a.id" class="acc">
            <div>
              <div>{{ typeName(a.accountType) }} · {{ accountLabel(a.accountNo) }}</div>
              <div class="vx-tiny vx-dim">{{ a.accountName }}</div>
            </div>
            <div class="acc-ops">
              <span v-if="a.isDefault === 1" class="vx-tag acc">默认</span>
              <el-button v-else size="small" link @click="setDefault(a.id)">设为默认</el-button>
              <el-button size="small" link @click="removeAccount(a.id)">删除</el-button>
            </div>
          </div>
        </div>

      </div>
    </div>

    <!-- 提现弹窗 -->
    <el-dialog v-model="withdrawVisible" title="申请提现" width="420px">
      <div class="vx-tiny vx-mut" style="margin-bottom: 10px">
        可提现 {{ money(wallet.available) }}，最低提现 {{ money(minWithdraw) }}，提交后需管理员审核。
      </div>
      <el-input-number v-model="withdrawAmount" :min="minWithdraw" :max="wallet.available" :step="10" style="width: 100%" />
      <div class="vx-tiny vx-dim" style="margin-top: 10px">
        收款账户：{{ accounts[0] ? typeName(accounts[0].accountType) + ' 尾号 ' + accounts[0].accountNo.slice(-4) : '未添加' }}
      </div>
      <template #footer>
        <el-button @click="withdrawVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="doWithdraw">提交申请</el-button>
      </template>
    </el-dialog>

    <!-- 添加账户 -->
    <el-dialog v-model="accountVisible" title="添加收款账户" width="420px">
      <el-form label-position="top">
        <el-form-item label="账户类型">
          <el-radio-group v-model="accForm.accountType">
            <el-radio-button value="ALIPAY">支付宝</el-radio-button>
            <el-radio-button value="WECHAT">微信</el-radio-button>
            <el-radio-button value="BANK">银行卡</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="账号">
          <el-input v-model="accForm.accountNo" placeholder="支付宝/微信账号或银行卡号" />
        </el-form-item>
        <el-form-item label="开户名">
          <el-input v-model="accForm.accountName" placeholder="真实姓名" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="accountVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="addAccount">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { walletApi, publicApi } from '@/api'
import { money, dt, WITHDRAW_STATUS, LEDGER_TYPE } from '@/utils/format'

const loading = ref(false)
const saving = ref(false)
const wallet = reactive({ transiting: 0, available: 0, frozen: 0, withdrawing: 0, withdrawn: 0, debt: 0 })
const ledgers = ref([])
const withdrawals = ref([])
const accounts = ref([])
const minWithdraw = ref(10)

const withdrawVisible = ref(false)
const withdrawAmount = ref(0)
const accountVisible = ref(false)
const accForm = reactive({ accountType: 'ALIPAY', accountNo: '', accountName: '' })

function wdConf(s) {
  return WITHDRAW_STATUS[s] || { text: s, type: '' }
}

function typeName(t) {
  return { ALIPAY: '支付宝', WECHAT: '微信', BANK: '银行卡' }[t] || t
}

/** 邮箱类账号展示完整邮箱，其他账号只显示尾号 */
function accountLabel(no) {
  if (!no) return '-'
  if (no.includes('@')) return no
  return '尾号 ' + no.slice(-4)
}

async function load() {
  loading.value = true
  try {
    const data = await walletApi.info()
    Object.assign(wallet, data.wallet)
    ledgers.value = data.ledgers || []
    withdrawals.value = data.withdrawals || []
    accounts.value = data.accounts || []
  } finally {
    loading.value = false
  }
}

async function doWithdraw() {
  if (!accounts.value.length) {
    ElMessage.warning('请先添加收款账户')
    accountVisible.value = true
    return
  }
  saving.value = true
  try {
    await walletApi.withdraw(withdrawAmount.value)
    ElMessage.success('提现申请已提交，等待审核')
    withdrawVisible.value = false
    await load()
  } finally {
    saving.value = false
  }
}

async function addAccount() {
  if (!accForm.accountNo || !accForm.accountName) {
    ElMessage.warning('请填写完整账户信息')
    return
  }
  saving.value = true
  try {
    await walletApi.addAccount({ ...accForm })
    ElMessage.success('收款账户已添加')
    accountVisible.value = false
    accForm.accountNo = ''
    accForm.accountName = ''
    await load()
  } finally {
    saving.value = false
  }
}

async function setDefault(id) {
  await walletApi.setDefault(id)
  await load()
}

async function removeAccount(id) {
  await ElMessageBox.confirm('确定删除这个收款账户？', '删除账户')
  await walletApi.removeAccount(id)
  ElMessage.success('已删除')
  await load()
}

onMounted(async () => {
  const cfg = await publicApi.config()
  minWithdraw.value = Number(cfg['withdraw.min'] || 10)
  withdrawAmount.value = minWithdraw.value
  await load()
})
</script>

<style scoped>
.debt {
  margin-bottom: 14px;
  padding: 10px 14px;
  border-radius: 10px;
  background: rgba(255, 95, 109, 0.08);
  border: 1px solid rgba(255, 95, 109, 0.25);
  color: var(--danger);
  font-size: 12.5px;
}

.layout {
  display: grid;
  grid-template-columns: 1.35fr 0.85fr;
  gap: 16px;
  align-items: start;
}

.col {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.sec-h {
  margin: 0 0 12px;
  font-size: 14px;
}

.w-row,
.l-row {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  padding: 10px 0;
  border-top: 1px solid var(--line);
}

.w-right {
  text-align: right;
  display: flex;
  flex-direction: column;
  gap: 4px;
  align-items: flex-end;
}

.w-right b {
  font-family: var(--mono);
  font-size: 14px;
}

.l-type {
  font-size: 13px;
  display: flex;
  gap: 8px;
  align-items: baseline;
}

.l-amount {
  font-family: var(--mono);
  font-size: 14px;
  font-weight: 600;
  white-space: nowrap;
}

.l-amount.in {
  color: var(--ok);
}

.l-amount.out {
  color: var(--danger);
}

.acc {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 9px 0;
  border-top: 1px solid var(--line);
  font-size: 13px;
}

.acc-ops {
  display: flex;
  align-items: center;
  gap: 6px;
}

.note {
  font-size: 12.5px;
  color: var(--mut);
  padding: 5px 0;
}

.note b {
  color: var(--txt);
  margin-right: 6px;
}

@media (max-width: 980px) {
  .layout {
    grid-template-columns: 1fr;
  }
}
</style>
