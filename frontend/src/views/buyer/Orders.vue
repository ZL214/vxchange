<template>
  <div class="vx-page">
    <div class="vx-between head">
      <div>
        <div class="vx-sec">My orders</div>
        <h1 class="vx-title">我的订单</h1>
      </div>
      <router-link to="/refunds" class="link">退款记录 →</router-link>
    </div>

    <div class="tabs">
      <button
        v-for="t in tabs"
        :key="t.value"
        class="tab"
        :class="{ on: status === t.value }"
        @click="pick(t.value)"
      >
        {{ t.label }}
        <i v-if="counts[t.value]">{{ counts[t.value] }}</i>
      </button>
    </div>

    <div v-loading="loading" class="list">
      <div v-for="o in list" :key="o.id" class="order" @click="$router.push('/orders/' + o.id)">
        <div class="o-thumb" :style="gameStyle(o.gameSnapshot)">
          {{ gameMark(o.gameSnapshot) }}
        </div>
        <div class="o-main">
          <div class="o-top">
            <span class="o-title">{{ o.titleSnapshot }}</span>
            <span class="vx-tag" :class="statusConf(o.status).type">{{ statusConf(o.status).text }}</span>
          </div>
          <div class="o-meta">
            <span class="vx-mono">{{ o.orderNo }}</span>
            <span>{{ dt(o.createdAt) }}</span>
            <span>{{ o.mode === 'RENT' ? '租用 ' + o.days + ' 天' : '整号购买' }}</span>
            <span>卖家 {{ o.sellerName }}</span>
          </div>
          <div class="o-tip" :class="{ urgent: urgent(o) }">{{ tip(o) }}</div>
        </div>
        <div class="o-right">
          <div class="o-amount">{{ money(o.totalAmount) }}</div>
          <el-button
            size="small"
            :type="o.status === 'TO_PAY' ? 'primary' : 'default'"
            @click.stop="primaryAction(o)"
          >
            {{ actionText(o) }}
          </el-button>
        </div>
      </div>
      <div v-if="!loading && list.length === 0" class="vx-empty">
        还没有订单，去市场挑一个喜欢的账号吧
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { orderApi } from '@/api'
import { money, dt, gameStyle, gameMark, ORDER_STATUS, remainText } from '@/utils/format'

const router = useRouter()
const tabs = [
  { value: 'ALL', label: '全部' },
  { value: 'TO_PAY', label: '待付款' },
  { value: 'TO_DELIVER', label: '待交付' },
  { value: 'TO_ACCEPT', label: '待验收' },
  { value: 'RENTING', label: '租赁中' },
  { value: 'COMPLETED', label: '已完成' },
  { value: 'DISPUTE', label: '纠纷中' }
]

const status = ref('ALL')
const list = ref([])
const all = ref([])
const loading = ref(false)

const counts = computed(() => {
  const map = {}
  all.value.forEach((o) => {
    map[o.status] = (map[o.status] || 0) + 1
  })
  return map
})

function statusConf(s) {
  return ORDER_STATUS[s] || { text: s, type: '' }
}

function tip(o) {
  if (o.status === 'TO_PAY') return '订单待支付，支付后卖家开始交付'
  if (o.status === 'TO_DELIVER') return '等待卖家交付 · ' + remainText(o.deliverDeadline)
  if (o.status === 'TO_ACCEPT') return '账号已交付，请尽快验号 · ' + remainText(o.acceptDeadline)
  if (o.status === 'RENTING') return '租赁中 · 租期结束 ' + remainText(o.rentEndAt)
  if (o.status === 'COMPLETED')
    return o.afterSaleUntil && Date.now() < o.afterSaleUntil
      ? '已完成 · 售后期 ' + remainText(o.afterSaleUntil)
      : '交易已完成'
  if (o.status === 'DISPUTE') return '纠纷处理中 · 资金已冻结'
  if (o.status === 'CANCELLED') return o.cancelReason || '订单已取消'
  if (o.status === 'REFUNDED') return '已退款 ' + money(o.refundAmount)
  return ''
}

function urgent(o) {
  const ts =
    o.status === 'TO_DELIVER' ? o.deliverDeadline : o.status === 'TO_ACCEPT' ? o.acceptDeadline : o.rentEndAt
  return ts && ts - Date.now() < 3600000
}

function actionText(o) {
  if (o.status === 'TO_PAY') return '去支付'
  if (o.status === 'TO_ACCEPT') return '去验收'
  if (o.status === 'DISPUTE') return '查看纠纷'
  return '查看详情'
}

async function primaryAction(o) {
  if (o.status === 'TO_PAY') {
    try {
      await ElMessageBox.confirm(
        `确认支付 ${money(o.totalAmount)}？资金将进入平台托管，确认收货后才会结算给卖家。`,
        '模拟支付',
        { confirmButtonText: '确认支付', cancelButtonText: '再想想' }
      )
      await orderApi.pay(o.id)
      ElMessage.success('支付成功，等待卖家交付')
      await load()
    } catch (e) {
      /* 取消 */
    }
    return
  }
  router.push('/orders/' + o.id)
}

function pick(v) {
  status.value = v
  load()
}

async function load() {
  loading.value = true
  try {
    all.value = await orderApi.buyer('ALL')
    list.value = status.value === 'ALL' ? all.value : all.value.filter((o) => o.status === status.value)
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.head {
  margin-bottom: 16px;
}

.link {
  font-size: 13px;
  color: var(--acc);
}

.tabs {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
  margin-bottom: 16px;
}

.tab {
  padding: 7px 14px;
  border-radius: 9px;
  border: 1px solid var(--line);
  background: var(--card);
  color: var(--mut);
  font-size: 13px;
}

.tab.on {
  color: var(--acc);
  border-color: rgba(191, 242, 100, 0.4);
  background: var(--acc-dim);
}

.tab i {
  font-style: normal;
  font-size: 10px;
  background: var(--line-2);
  border-radius: 6px;
  padding: 0 5px;
  margin-left: 4px;
  font-family: var(--mono);
}

.list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.order {
  display: flex;
  gap: 14px;
  align-items: center;
  background: var(--card);
  border: 1px solid var(--line);
  border-radius: var(--r);
  padding: 14px 16px;
  cursor: pointer;
  transition: 0.16s;
}

.order:hover {
  border-color: var(--line-2);
  background: var(--card-2);
}

.o-thumb {
  width: 62px;
  height: 62px;
  border-radius: 10px;
  display: grid;
  place-items: center;
  font-family: var(--mono);
  font-weight: 700;
  font-size: 15px;
  color: rgba(255, 255, 255, 0.92);
  flex-shrink: 0;
}

.o-main {
  flex: 1;
  min-width: 0;
}

.o-top {
  display: flex;
  align-items: center;
  gap: 10px;
}

.o-title {
  font-size: 14px;
  font-weight: 600;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.o-meta {
  display: flex;
  gap: 14px;
  font-size: 11.5px;
  color: var(--dim);
  margin: 5px 0;
  flex-wrap: wrap;
}

.o-tip {
  font-size: 12px;
  color: var(--mut);
}

.o-tip.urgent {
  color: var(--warn);
}

.o-right {
  text-align: right;
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 8px;
}

.o-amount {
  font-family: var(--mono);
  font-size: 17px;
  color: var(--acc);
  font-weight: 700;
}
</style>
