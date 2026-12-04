<template>
  <div class="vx-page">
    <div class="vx-sec">Seller orders</div>
    <h1 class="vx-title">订单管理</h1>
    <div style="height: 16px"></div>

    <div class="tabs">
      <button
        v-for="t in tabs"
        :key="t.value"
        class="tab"
        :class="{ on: status === t.value }"
        @click="status = t.value"
      >
        {{ t.label }}
      </button>
    </div>

    <div v-loading="loading" class="list">
      <div v-for="o in filtered" :key="o.id" class="item" @click="$router.push('/seller/orders/' + o.id)">
        <div class="thumb" :style="gameStyle(o.gameSnapshot)">{{ gameMark(o.gameSnapshot) }}</div>
        <div class="main">
          <div class="vx-row" style="gap: 10px">
            <span class="title">{{ o.titleSnapshot }}</span>
            <span class="vx-tag" :class="statusConf(o.status).type">{{ statusConf(o.status).text }}</span>
          </div>
          <div class="meta">
            <span class="vx-mono">{{ o.orderNo }}</span>
            <span>买家 {{ o.buyerName }}</span>
            <span>{{ o.mode === 'RENT' ? '租用 ' + o.days + ' 天' : '整号购买' }}</span>
            <span>{{ dt(o.createdAt) }}</span>
          </div>
          <div class="tip" :class="{ urgent: urgent(o) }">{{ tip(o) }}</div>
        </div>
        <div class="right">
          <b>{{ money(o.sellerIncome) }}</b>
          <span class="vx-tiny vx-dim">你的应得</span>
          <el-button
            v-if="o.status === 'TO_DELIVER'"
            type="primary"
            size="small"
            @click.stop="$router.push('/seller/orders/' + o.id)"
          >
            去交付
          </el-button>
          <el-button
            v-else-if="o.status === 'DISPUTE'"
            type="warning"
            size="small"
            @click.stop="$router.push('/seller/disputes')"
          >
            去答辩
          </el-button>
        </div>
      </div>
      <div v-if="!loading && filtered.length === 0" class="vx-empty">暂无订单</div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { orderApi } from '@/api'
import { money, dt, remainText, gameStyle, gameMark, ORDER_STATUS } from '@/utils/format'

const route = useRoute()
const tabs = [
  { value: 'ALL', label: '全部' },
  { value: 'TO_DELIVER', label: '待交付' },
  { value: 'TO_ACCEPT', label: '待验收' },
  { value: 'RENTING', label: '租赁中' },
  { value: 'COMPLETED', label: '已完成' },
  { value: 'DISPUTE', label: '纠纷中' }
]

const status = ref(route.query.status || 'ALL')
const list = ref([])
const loading = ref(false)

const filtered = computed(() =>
  status.value === 'ALL' ? list.value : list.value.filter((o) => o.status === status.value)
)

function statusConf(s) {
  return ORDER_STATUS[s] || { text: s, type: '' }
}

function tip(o) {
  if (o.status === 'TO_DELIVER') return '买家已付款，请在 ' + remainText(o.deliverDeadline) + ' 内交付'
  if (o.status === 'TO_ACCEPT') return '已交付，等待买家验收 · ' + remainText(o.acceptDeadline)
  if (o.status === 'RENTING') return '租赁中 · 租期结束 ' + remainText(o.rentEndAt)
  if (o.status === 'COMPLETED') return '已结算，金额在售后期内为「在途」'
  if (o.status === 'DISPUTE') return '买家已申诉，请尽快答辩'
  if (o.status === 'CANCELLED') return o.cancelReason || '订单已取消'
  return ''
}

function urgent(o) {
  const ts = o.status === 'TO_DELIVER' ? o.deliverDeadline : null
  return ts && ts - Date.now() < 3600000
}

onMounted(async () => {
  loading.value = true
  try {
    list.value = await orderApi.seller('ALL')
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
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

.list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.item {
  display: flex;
  gap: 14px;
  align-items: center;
  background: var(--card);
  border: 1px solid var(--line);
  border-radius: var(--r);
  padding: 14px 16px;
  cursor: pointer;
}

.item:hover {
  background: var(--card-2);
}

.thumb {
  width: 54px;
  height: 54px;
  border-radius: 10px;
  display: grid;
  place-items: center;
  color: #fff;
  font-family: var(--mono);
  font-weight: 700;
  font-size: 13px;
  flex-shrink: 0;
}

.main {
  flex: 1;
  min-width: 0;
}

.title {
  font-size: 14px;
  font-weight: 600;
}

.meta {
  display: flex;
  gap: 14px;
  font-size: 11.5px;
  color: var(--dim);
  margin: 4px 0;
  flex-wrap: wrap;
}

.tip {
  font-size: 12px;
  color: var(--mut);
}

.tip.urgent {
  color: var(--warn);
}

.right {
  text-align: right;
  display: flex;
  flex-direction: column;
  gap: 4px;
  align-items: flex-end;
}

.right b {
  font-family: var(--mono);
  color: var(--acc);
  font-size: 16px;
}
</style>
