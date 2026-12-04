<template>
  <div class="vx-page">
    <div class="vx-sec">Refund records</div>
    <h1 class="vx-title">退款记录</h1>
    <div style="height: 16px"></div>

    <div v-loading="loading" class="list">
      <div v-for="o in list" :key="o.id" class="row" @click="$router.push('/orders/' + o.id)">
        <div class="main">
          <div class="vx-row" style="gap: 10px">
            <span class="vx-mono">{{ o.orderNo }}</span>
            <span class="vx-tag" :class="o.status === 'REFUNDED' ? 'danger' : 'ok'">
              {{ o.status === 'REFUNDED' ? '已退款' : '部分退款' }}
            </span>
          </div>
          <div class="title">{{ o.titleSnapshot }}</div>
          <div class="vx-tiny vx-dim">{{ o.refundReason }} · {{ dt(o.refundAt) }}</div>
        </div>
        <div class="amount">
          <b>{{ money(o.refundAmount) }}</b>
          <span>原路退回</span>
        </div>
      </div>
      <div v-if="!loading && list.length === 0" class="vx-empty">暂无退款记录，说明你的交易都很顺利</div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { orderApi } from '@/api'
import { money, dt } from '@/utils/format'

const list = ref([])
const loading = ref(false)

onMounted(async () => {
  loading.value = true
  try {
    const all = await orderApi.buyer('ALL')
    list.value = all.filter((o) => o.refundAmount > 0)
  } finally {
    loading.value = false
  }
})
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
  cursor: pointer;
}

.row:hover {
  background: var(--card-2);
}

.title {
  font-size: 13.5px;
  margin: 4px 0;
}

.amount {
  text-align: right;
}

.amount b {
  display: block;
  font-family: var(--mono);
  color: var(--danger);
  font-size: 17px;
}

.amount span {
  font-size: 11.5px;
  color: var(--dim);
}
</style>
