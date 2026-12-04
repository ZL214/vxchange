<template>
  <div class="vx-page">
    <div class="vx-sec">My disputes</div>
    <h1 class="vx-title">我的申诉</h1>
    <div style="height: 16px"></div>

    <div v-loading="loading" class="list">
      <div v-for="d in list" :key="d.id" class="card">
        <div class="vx-between">
          <div class="vx-row" style="gap: 10px">
            <span class="vx-mono">{{ d.disputeNo }}</span>
            <span class="vx-tag" :class="stateConf(d.state).type">{{ stateConf(d.state).text }}</span>
          </div>
          <span class="vx-tiny vx-dim">{{ dt(d.createdAt) }}</span>
        </div>
        <div class="reason">{{ d.reason }}</div>
        <div class="desc">{{ d.description }}</div>
        <div v-if="d.sellerReply" class="reply">卖家答辩：{{ d.sellerReply }}</div>
        <div v-if="d.state === 'DONE'" class="verdict">
          裁决：{{ verdictText(d.verdict) }}
          <template v-if="d.refundAmount"> · 退款 {{ money(d.refundAmount) }}</template>
          <div v-if="d.adminNote" class="vx-tiny vx-dim">平台说明：{{ d.adminNote }}</div>
        </div>
        <div class="foot">
          <el-button size="small" @click="$router.push('/orders/' + d.orderId)">查看订单</el-button>
        </div>
      </div>
      <div v-if="!loading && list.length === 0" class="vx-empty">没有申诉记录，交易都很顺利</div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { disputeApi } from '@/api'
import { money, dt, DISPUTE_STATE } from '@/utils/format'

const list = ref([])
const loading = ref(false)

function stateConf(s) {
  return DISPUTE_STATE[s] || { text: s, type: '' }
}

function verdictText(v) {
  return { FULL_REFUND: '全额退款', PART_REFUND: '部分退款', REJECT: '驳回申诉' }[v] || v
}

onMounted(async () => {
  loading.value = true
  try {
    list.value = await disputeApi.my()
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.card {
  background: var(--card);
  border: 1px solid var(--line);
  border-radius: var(--r);
  padding: 16px;
}

.reason {
  font-size: 14px;
  font-weight: 600;
  margin: 10px 0 4px;
}

.desc {
  font-size: 13px;
  color: var(--mut);
  line-height: 1.75;
}

.reply {
  margin-top: 10px;
  font-size: 12.5px;
  color: var(--mut);
  background: var(--card-2);
  border-left: 2px solid var(--line-2);
  padding: 8px 10px;
  border-radius: 6px;
}

.verdict {
  margin-top: 10px;
  font-size: 13px;
  color: var(--acc);
  background: var(--acc-dim);
  border-radius: 8px;
  padding: 8px 10px;
}

.foot {
  margin-top: 12px;
  text-align: right;
}
</style>
