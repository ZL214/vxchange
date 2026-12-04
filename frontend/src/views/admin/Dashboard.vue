<template>
  <div v-loading="loading">
    <div class="vx-grid vx-grid-4">
      <div class="vx-stat">
        <div class="vx-stat-val">{{ money(stats.gmv) }}</div>
        <div class="vx-stat-label">累计 GMV</div>
      </div>
      <div class="vx-stat">
        <div class="vx-stat-val">{{ stats.totalOrders }}</div>
        <div class="vx-stat-label">订单总数</div>
      </div>
      <div class="vx-stat">
        <div class="vx-stat-val acc">{{ money(stats.fee) }}</div>
        <div class="vx-stat-label">平台服务费收入</div>
      </div>
      <div class="vx-stat">
        <div class="vx-stat-val" :class="{ danger: stats.disputeRate > 10 }">{{ stats.disputeRate }}%</div>
        <div class="vx-stat-label">纠纷率</div>
      </div>
    </div>

    <div class="vx-grid vx-grid-3" style="margin-top: 14px">
      <div class="vx-card chart-card">
        <div class="vx-between">
          <h3 class="sec-h">近 7 日成交</h3>
          <span class="vx-tiny vx-dim">今日 {{ money(stats.todayGmv) }} / {{ stats.todayOrders }} 单</span>
        </div>
        <div class="bars">
          <div v-for="d in stats.daily" :key="d.label" class="bar-col">
            <span class="bar-val">{{ d.gmv > 0 ? (d.gmv / 1000).toFixed(1) + 'k' : '' }}</span>
            <div class="bar" :style="{ height: barHeight(d.gmv) + 'px' }"></div>
            <span class="bar-label">{{ d.label }}</span>
          </div>
        </div>
      </div>

      <div class="vx-card">
        <h3 class="sec-h">待处理事项</h3>
        <div class="todo" @click="$router.push('/admin/audit')">
          <span>待审核商品</span><b>{{ stats.pendingProducts }}</b>
        </div>
        <div class="todo" @click="$router.push('/admin/disputes')">
          <span>待裁决纠纷</span><b class="danger">{{ disputeCount }}</b>
        </div>
        <div class="todo" @click="$router.push('/admin/withdraw')">
          <span>待审核提现</span><b>{{ withdrawCount }}</b>
        </div>
        <div class="todo">
          <span>在售账号</span><b>{{ stats.onSale }}</b>
        </div>
      </div>

      <div class="vx-card">
        <h3 class="sec-h">资金与用户</h3>
        <div class="todo">
          <span>托管中资金</span><b class="acc">{{ money(stats.pooledAmount) }}</b>
        </div>
        <div class="todo">
          <span>待提现金额</span><b>{{ money(stats.pendingWithdraw) }}</b>
        </div>
        <div class="todo">
          <span>近 7 日活跃用户</span><b>{{ stats.activeUsers }}</b>
        </div>
      </div>
    </div>

    <div class="vx-card" style="margin-top: 14px">
      <div class="vx-between" style="margin-bottom: 10px">
        <h3 class="sec-h" style="margin: 0">最近订单</h3>
        <span class="vx-tiny vx-dim">共 {{ orders.length }} 笔</span>
      </div>
      <el-table :data="orders.slice(0, 8)" size="small">
        <el-table-column prop="order.orderNo" label="订单号" width="210" />
        <el-table-column label="商品" min-width="200">
          <template #default="{ row }">{{ row.order.titleSnapshot }}</template>
        </el-table-column>
        <el-table-column prop="order.buyerName" label="买家" width="100" />
        <el-table-column prop="order.sellerName" label="卖家" width="100" />
        <el-table-column label="金额" width="110">
          <template #default="{ row }">
            <span class="vx-mono">{{ money(row.order.totalAmount) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <span class="vx-tag" :class="statusConf(row.order.status).type">
              {{ statusConf(row.order.status).text }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="时间" width="120">
          <template #default="{ row }">{{ dt(row.order.createdAt) }}</template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { adminApi } from '@/api'
import { money, dt, ORDER_STATUS } from '@/utils/format'

const loading = ref(false)
const disputeCount = ref(0)
const withdrawCount = ref(0)
const orders = ref([])
const stats = reactive({
  gmv: 0, totalOrders: 0, fee: 0, disputeRate: 0, pendingProducts: 0,
  pendingWithdraw: 0, todayOrders: 0, todayGmv: 0, activeUsers: 0,
  pooledAmount: 0, onSale: 0, daily: []
})

function statusConf(s) {
  return ORDER_STATUS[s] || { text: s, type: '' }
}

function barHeight(gmv) {
  const max = Math.max(...(stats.daily || []).map((d) => d.gmv), 1000)
  return Math.max(6, Math.round((gmv / max) * 118))
}

onMounted(async () => {
  loading.value = true
  try {
    const [s, d1, d2, w, o] = await Promise.all([
      adminApi.stats(),
      adminApi.disputes('SELLER_REPLY'),
      adminApi.disputes('JUDGING'),
      adminApi.withdrawals('PENDING'),
      adminApi.orders('ALL')
    ])
    Object.assign(stats, s)
    disputeCount.value = (d1?.length || 0) + (d2?.length || 0)
    withdrawCount.value = w?.length || 0
    orders.value = o || []
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.sec-h {
  margin: 0 0 12px;
  font-size: 14px;
}

.danger {
  color: var(--danger) !important;
}

.bars {
  display: flex;
  align-items: flex-end;
  gap: 10px;
  height: 160px;
  padding-top: 18px;
}

.bar-col {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: flex-end;
  height: 100%;
}

.bar {
  width: 100%;
  max-width: 26px;
  background: linear-gradient(180deg, #bff264, rgba(191, 242, 100, 0.25));
  border-radius: 5px 5px 2px 2px;
  min-height: 6px;
}

.bar-val {
  font-family: var(--mono);
  font-size: 10px;
  color: var(--dim);
  margin-bottom: 4px;
  height: 12px;
}

.bar-label {
  font-size: 10.5px;
  color: var(--dim);
  margin-top: 6px;
}

.todo {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 9px 0;
  border-bottom: 1px dashed var(--line);
  font-size: 13px;
  color: var(--mut);
  cursor: pointer;
}

.todo:hover {
  color: var(--txt);
}

.todo b {
  font-family: var(--mono);
  color: var(--txt);
  font-size: 15px;
}

.todo b.acc {
  color: var(--acc);
}

.todo b.danger {
  color: var(--danger);
}

.chart-card {
  grid-column: span 1;
}
</style>
