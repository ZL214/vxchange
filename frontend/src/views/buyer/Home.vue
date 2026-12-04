<template>
  <div class="vx-page">
    <section class="hero">
      <div class="hero-left">
        <div class="vx-sec">Account escrow · 担保交易</div>
        <h1>买号不怕被找回<br />钱先由平台托管</h1>
        <p class="lead">
          整号出售与账号出租，付款后资金冻结在平台。买家验收 72 小时内可申请售后，
          确认收货后卖家才结算，售后期满才能提现。
        </p>
        <div class="search">
          <el-input
            v-model="keyword"
            size="large"
            placeholder="搜索游戏、区服或账号特征，例如「荣耀王者」"
            @keyup.enter="goMarket"
          >
            <template #append>
              <el-button @click="goMarket">搜账号</el-button>
            </template>
          </el-input>
        </div>
        <div class="stats">
          <div>
            <b>{{ num(stats.onSale) }}</b>
            <span>在售账号</span>
          </div>
          <div>
            <b>{{ num(stats.sold) }}</b>
            <span>累计订单</span>
          </div>
          <div>
            <b>{{ stats.disputeRate }}%</b>
            <span>纠纷率</span>
          </div>
          <div>
            <b>{{ stats.acceptHours }}h</b>
            <span>验收时长</span>
          </div>
        </div>
      </div>

      <div class="hero-right">
        <div class="flow-card">
          <div class="vx-sec">资金流转</div>
          <div class="flow">
            <div class="step"><i>01</i><div><b>买家付款</b><span>钱进入平台托管账户</span></div></div>
            <div class="step"><i>02</i><div><b>卖家交付</b><span>账号密码加密保存，仅买家可见</span></div></div>
            <div class="step"><i>03</i><div><b>买家验收</b><span>72 小时内可发起售后</span></div></div>
            <div class="step"><i>04</i><div><b>结算卖家</b><span>售后期满 7 天转为可提现</span></div></div>
          </div>
        </div>
      </div>
    </section>

    <el-alert
      v-if="notice"
      class="notice"
      :title="notice.title"
      :description="notice.content"
      type="success"
      :closable="true"
      show-icon
    />

    <section class="block">
      <div class="vx-between">
        <div>
          <div class="vx-sec">Hot accounts</div>
          <h2 class="vx-title">近期热门账号</h2>
        </div>
        <router-link to="/market" class="more">查看全部 →</router-link>
      </div>
      <div v-loading="loading" class="vx-grid vx-grid-3 grid-gap">
        <ProductCard v-for="p in hot" :key="p.id" :p="p" />
        <div v-if="!loading && hot.length === 0" class="vx-empty" style="grid-column: 1/-1">
          还没有在售账号，去卖家中心发布一个试试
        </div>
      </div>
    </section>

    <section class="block">
      <div class="vx-sec">Why escrow</div>
      <h2 class="vx-title">为什么要在平台交易</h2>
      <div class="vx-grid vx-grid-3 grid-gap">
        <div class="vx-card">
          <div class="ic">◈</div>
          <h3>资金不直接给卖家</h3>
          <p>买家付款后钱在平台托管，卖家无法提前拿走。超时未交付自动全额退款。</p>
        </div>
        <div class="vx-card">
          <div class="ic">⚖</div>
          <h3>纠纷平台仲裁</h3>
          <p>买家申诉举证，卖家 48 小时内答辩，管理员裁决全额或部分退款，全程留痕。</p>
        </div>
        <div class="vx-card">
          <div class="ic">◎</div>
          <h3>账号信息加密</h3>
          <p>账号密码 AES 加密存储，只在验收期对买家可见，交易结束自动隐藏。</p>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { publicApi } from '@/api'
import { num } from '@/utils/format'
import ProductCard from '@/components/ProductCard.vue'

const router = useRouter()
const keyword = ref('')
const hot = ref([])
const loading = ref(false)
const notice = ref(null)
const stats = ref({ onSale: 0, sold: 0, disputeRate: 0, acceptHours: 72 })

function goMarket() {
  router.push({ path: '/market', query: keyword.value ? { keyword: keyword.value } : {} })
}

onMounted(async () => {
  loading.value = true
  try {
    const [h, s, notices] = await Promise.all([publicApi.hot(6), publicApi.home(), publicApi.notices()])
    hot.value = h
    stats.value = s
    notice.value = notices?.[0] || null
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.hero {
  display: grid;
  grid-template-columns: 1.15fr 0.85fr;
  gap: 34px;
  padding: 34px 0 30px;
  align-items: center;
}

h1 {
  font-size: 40px;
  line-height: 1.22;
  margin: 6px 0 16px;
  letter-spacing: -0.6px;
}

.lead {
  color: var(--mut);
  max-width: 520px;
  line-height: 1.85;
  font-size: 14.5px;
}

.search {
  max-width: 520px;
  margin: 24px 0 22px;
}

.stats {
  display: flex;
  gap: 34px;
}

.stats b {
  font-family: var(--mono);
  font-size: 24px;
  color: var(--acc);
  display: block;
  line-height: 1.2;
}

.stats span {
  font-size: 12px;
  color: var(--dim);
}

.flow-card {
  background: var(--card);
  border: 1px solid var(--line);
  border-radius: 16px;
  padding: 20px;
}

.flow {
  display: flex;
  flex-direction: column;
  gap: 15px;
}

.step {
  display: flex;
  gap: 12px;
  align-items: flex-start;
}

.step i {
  font-family: var(--mono);
  font-style: normal;
  font-size: 11px;
  color: var(--acc);
  border: 1px solid rgba(191, 242, 100, 0.35);
  background: var(--acc-dim);
  border-radius: 7px;
  padding: 2px 6px;
}

.step b {
  font-size: 13.5px;
  display: block;
}

.step span {
  font-size: 12px;
  color: var(--mut);
}

.notice {
  margin: 6px 0 4px;
  background: rgba(78, 216, 160, 0.08) !important;
  border: 1px solid rgba(78, 216, 160, 0.25) !important;
}

.block {
  margin-top: 44px;
}

.grid-gap {
  margin-top: 16px;
}

.more {
  font-size: 13px;
  color: var(--acc);
}

h3 {
  font-size: 15px;
  margin: 12px 0 8px;
}

.vx-card p {
  color: var(--mut);
  font-size: 13px;
  line-height: 1.75;
  margin: 0;
}

.ic {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  border: 1px solid var(--line-2);
  background: var(--card-2);
  color: var(--acc);
  display: grid;
  place-items: center;
  font-size: 15px;
}

@media (max-width: 980px) {
  .hero {
    grid-template-columns: 1fr;
  }
  h1 {
    font-size: 30px;
  }
}
</style>
