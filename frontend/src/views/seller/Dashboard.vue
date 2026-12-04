<template>
  <div class="vx-page">
    <div class="vx-between" style="margin-bottom: 16px">
      <div>
        <div class="vx-sec">Seller console</div>
        <h1 class="vx-title">卖家概览</h1>
      </div>
      <el-button type="primary" @click="$router.push('/seller/publish')">＋ 发布账号</el-button>
    </div>

    <div v-loading="loading" class="vx-grid vx-grid-4" style="margin-bottom: 16px">
      <div class="vx-stat">
        <div class="vx-stat-val">{{ money(wallet.transiting) }}</div>
        <div class="vx-stat-label">在途（售后期内，暂不可提）</div>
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
        <div class="vx-stat-val">{{ money(wallet.withdrawn) }}</div>
        <div class="vx-stat-label">累计已提现</div>
      </div>
    </div>

    <div v-if="wallet.debt > 0" class="debt">
      欠款 {{ money(wallet.debt) }}：退款时余额不足产生，后续结算会优先抵扣
    </div>

    <div class="vx-grid vx-grid-4" style="margin-bottom: 18px">
      <div class="todo" @click="$router.push('/seller/orders?status=TO_DELIVER')">
        <span>待交付订单</span><b>{{ todos.deliver }}</b>
      </div>
      <div class="todo" @click="$router.push('/seller/disputes')">
        <span>待答辩纠纷</span><b class="danger">{{ todos.dispute }}</b>
      </div>
      <div class="todo" @click="$router.push('/seller/products')">
        <span>待审核 / 被驳回</span><b>{{ todos.pending }}</b>
      </div>
      <div class="todo" @click="$router.push('/seller/wallet')">
        <span>可提现金额</span><b class="acc">{{ money(wallet.available) }}</b>
      </div>
    </div>

    <div class="layout">
      <div class="vx-card">
        <div class="vx-between" style="margin-bottom: 12px">
          <h3 class="sec-h">最近订单</h3>
          <router-link to="/seller/orders" class="link">全部订单 →</router-link>
        </div>
        <div v-if="orders.length === 0" class="vx-dim vx-tiny">暂无订单</div>
        <div v-for="o in orders.slice(0, 5)" :key="o.id" class="order" @click="$router.push('/seller/orders/' + o.id)">
          <div class="o-main">
            <div class="o-title">{{ o.titleSnapshot }}</div>
            <div class="vx-tiny vx-dim">{{ o.orderNo }} · {{ dt(o.createdAt) }}</div>
          </div>
          <div class="o-right">
            <b>{{ money(o.totalAmount) }}</b>
            <span class="vx-tag" :class="statusConf(o.status).type">{{ statusConf(o.status).text }}</span>
          </div>
        </div>
      </div>

      <div class="vx-card">
        <div class="vx-between" style="margin-bottom: 12px">
          <h3 class="sec-h">在售账号</h3>
          <router-link to="/seller/products" class="link">管理 →</router-link>
        </div>
        <div v-if="products.length === 0" class="vx-dim vx-tiny">还没有发布账号</div>
        <div v-for="p in products.slice(0, 5)" :key="p.id" class="order">
          <div class="o-main">
            <div class="o-title">{{ p.title }}</div>
            <div class="vx-tiny vx-dim">{{ p.game }} · {{ p.viewCount }} 次浏览</div>
          </div>
          <div class="o-right">
            <b class="acc">{{ priceText(p) }}</b>
            <span class="vx-tag" :class="prodConf(p.status).type">{{ prodConf(p.status).text }}</span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { walletApi, orderApi, productApi, disputeApi } from '@/api'
import { money, dt, priceText, ORDER_STATUS, PRODUCT_STATUS } from '@/utils/format'

const loading = ref(false)
const wallet = reactive({ transiting: 0, available: 0, frozen: 0, withdrawn: 0, debt: 0 })
const orders = ref([])
const products = ref([])
const disputes = ref([])

const todos = computed(() => ({
  deliver: orders.value.filter((o) => o.status === 'TO_DELIVER').length,
  dispute: disputes.value.filter((d) => d.state === 'SELLER_REPLY').length,
  pending: products.value.filter((p) => p.status === 'PENDING' || p.status === 'REJECTED').length
}))

function statusConf(s) {
  return ORDER_STATUS[s] || { text: s, type: '' }
}

function prodConf(s) {
  return PRODUCT_STATUS[s] || { text: s, type: '' }
}

onMounted(async () => {
  loading.value = true
  try {
    const [w, o, p, d] = await Promise.all([
      walletApi.info(),
      orderApi.seller('ALL'),
      productApi.my('ALL'),
      disputeApi.seller()
    ])
    Object.assign(wallet, w.wallet)
    orders.value = o
    products.value = p
    disputes.value = d
  } finally {
    loading.value = false
  }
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

.todo {
  background: var(--card);
  border: 1px solid var(--line);
  border-radius: var(--r);
  padding: 14px 16px;
  cursor: pointer;
  transition: 0.16s;
}

.todo:hover {
  background: var(--card-2);
  border-color: var(--line-2);
}

.todo span {
  font-size: 12px;
  color: var(--mut);
  display: block;
}

.todo b {
  font-family: var(--mono);
  font-size: 22px;
  display: block;
  margin-top: 4px;
}

.todo b.danger {
  color: var(--danger);
}

.todo b.acc {
  color: var(--acc);
}

.layout {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}

.sec-h {
  margin: 0;
  font-size: 14px;
}

.link {
  font-size: 12.5px;
  color: var(--acc);
}

.order {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  padding: 10px 0;
  border-top: 1px solid var(--line);
  cursor: pointer;
}

.order:hover .o-title {
  color: var(--acc);
}

.o-title {
  font-size: 13px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  max-width: 320px;
}

.o-right {
  text-align: right;
  display: flex;
  flex-direction: column;
  gap: 4px;
  align-items: flex-end;
}

.o-right b {
  font-family: var(--mono);
  font-size: 13px;
}

.o-right b.acc {
  color: var(--acc);
}

@media (max-width: 900px) {
  .layout {
    grid-template-columns: 1fr;
  }
}
</style>
