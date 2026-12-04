<template>
  <div v-loading="loading" class="vx-page">
    <div v-if="detail" class="layout">
      <div class="left">
        <div class="banner" :style="gameStyle(p.game)">
          <span class="mk">{{ gameMark(p.game) }}</span>
          <div class="banner-info">
            <span class="vx-tag acc">{{ p.game }}</span>
            <span class="vx-tag">{{ p.server }}</span>
          </div>
        </div>

        <div class="vx-card info">
          <h1 class="title">{{ p.title }}</h1>
          <div class="attrs">
            <div v-for="a in attrs" :key="a.label" class="attr">
              <span>{{ a.label }}</span>
              <b>{{ a.value }}</b>
            </div>
          </div>
          <div class="desc-title">账号描述</div>
          <p class="desc">{{ p.description }}</p>
          <div class="safety">
            <div class="s-item">
              <b>资金托管</b>
              <span>确认收货前卖家拿不到钱</span>
            </div>
            <div class="s-item">
              <b>{{ config['accept.hours'] || 72 }} 小时验收</b>
              <span>期内发现问题可申请售后</span>
            </div>
            <div class="s-item">
              <b>信息加密</b>
              <span>账号密码仅验收期可见</span>
            </div>
          </div>
        </div>

        <div class="vx-card">
          <div class="vx-between">
            <h3 class="sec-h">卖家信息</h3>
            <span class="vx-tag">{{ detail.seller?.dealCount || 0 }} 笔成交</span>
          </div>
          <div class="seller-row">
            <div class="savatar">{{ (detail.seller?.nickname || 'S').slice(0, 1) }}</div>
            <div>
              <div class="sname">{{ detail.seller?.nickname }}</div>
              <div class="vx-tiny vx-dim">
                好评率 {{ ((detail.seller?.rating || 5) * 20).toFixed(0) }}% ·
                在售账号 {{ detail.seller?.sellCount || 0 }} 个
              </div>
            </div>
          </div>
        </div>

        <div class="vx-card">
          <div class="vx-between">
            <h3 class="sec-h">历史评价（{{ detail.reviews?.length || 0 }}）</h3>
          </div>
          <div v-if="!detail.reviews?.length" class="vx-dim vx-tiny" style="padding: 14px 0">
            该卖家还没有收到评价
          </div>
          <div v-for="r in detail.reviews" :key="r.id" class="review">
            <div class="rv-head">
              <b>{{ r.buyerName }}</b>
              <span class="stars">{{ '★'.repeat(r.star) }}</span>
              <span class="vx-dim vx-tiny">{{ dt(r.createdAt) }}</span>
            </div>
            <p class="rv-txt">{{ r.content }}</p>
            <div v-if="r.tags?.length" class="rv-tags">
              <span v-for="t in r.tags" :key="t" class="vx-tag">{{ t }}</span>
            </div>
            <div v-if="r.reply" class="rv-reply">卖家回复：{{ r.reply }}</div>
          </div>
        </div>
      </div>

      <div class="right">
        <div class="vx-card buybox">
          <div v-if="p.type !== 'SALE'" class="mode-tabs">
            <button v-if="p.type === 'BOTH'" :class="{ on: mode === 'SALE' }" @click="mode = 'SALE'">
              整号购买
            </button>
            <button :class="{ on: mode === 'RENT' }" @click="mode = 'RENT'">按天租用</button>
          </div>

          <div class="price-row">
            <template v-if="mode === 'SALE'">
              <span class="big">{{ money(p.price) }}</span>
              <span class="vx-dim vx-tiny">一口价</span>
            </template>
            <template v-else>
              <span class="big">{{ money(p.rentDay) }}</span>
              <span class="vx-dim vx-tiny">/ 天</span>
            </template>
          </div>

          <div v-if="mode === 'RENT'" class="days">
            <div class="vx-tiny vx-mut" style="margin-bottom: 6px">租期</div>
            <div class="day-chips">
              <button
                v-for="d in [1, 3, 7, 14, 30]"
                :key="d"
                :class="{ on: days === d }"
                @click="days = d"
              >
                {{ d }} 天
              </button>
            </div>
          </div>

          <div class="calc">
            <template v-if="mode === 'RENT'">
              <div class="c-row"><span>租金</span><b>{{ money(price.rent) }}</b></div>
              <div class="c-row">
                <span>押金（{{ Math.round((p.depositRate || 0.5) * 100) }}%，租期结束退还）</span>
                <b>{{ money(price.deposit) }}</b>
              </div>
              <div class="c-row total"><span>应付合计</span><b>{{ money(price.total) }}</b></div>
            </template>
            <template v-else>
              <div class="c-row"><span>售价</span><b>{{ money(price.total) }}</b></div>
              <div class="c-row"><span>平台服务费（卖家承担）</span><b>{{ money(price.fee) }}</b></div>
            </template>
          </div>

          <el-button type="primary" size="large" class="buy" :disabled="!canBuy" @click="openConfirm">
            {{ p.status !== 'ON_SALE' ? '该账号当前不可交易' : mode === 'RENT' ? '立即租用' : '立即购买' }}
          </el-button>
          <div class="vx-tiny vx-dim" style="text-align: center; margin-top: 10px">
            模拟支付，不会真实扣款
          </div>
        </div>
      </div>
    </div>

    <el-dialog v-model="confirmVisible" title="确认订单" width="440px">
      <div class="confirm">
        <div class="cf-title">{{ p.title }}</div>
        <div class="c-row"><span>交易方式</span><b>{{ mode === 'RENT' ? '租用 ' + days + ' 天' : '整号购买' }}</b></div>
        <div class="c-row"><span>租金</span><b>{{ money(price.rent) }}</b></div>
        <div class="c-row"><span>押金</span><b>{{ money(price.deposit) }}</b></div>
        <div class="c-row total"><span>应付</span><b>{{ money(price.total) }}</b></div>
      </div>
      <template #footer>
        <el-button @click="submit(false)">仅创建订单</el-button>
        <el-button type="primary" :loading="submitting" @click="submit(true)">创建并支付</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { publicApi, orderApi } from '@/api'
import { money, dt, gameStyle, gameMark } from '@/utils/format'
import { useUserStore } from '@/store/user'

const route = useRoute()
const router = useRouter()
const store = useUserStore()

const detail = ref(null)
const loading = ref(false)
const mode = ref('SALE')
const days = ref(7)
const config = ref({})
const confirmVisible = ref(false)
const submitting = ref(false)
const price = reactive({ rent: 0, deposit: 0, total: 0, fee: 0 })

const p = computed(() => detail.value?.product || {})
const canBuy = computed(() => p.value.status === 'ON_SALE')

const attrs = computed(() => [
  { label: '等级', value: p.value.level || '-' },
  { label: '段位', value: p.value.rankName || '-' },
  { label: '英雄/角色', value: p.value.heroes ?? '-' },
  { label: '皮肤数', value: p.value.skins ?? '-' },
  { label: '绑定情况', value: p.value.bindInfo || '-' },
  { label: '封禁记录', value: p.value.banInfo || '-' },
  { label: '浏览', value: p.value.viewCount ?? 0 },
  { label: '商品编号', value: p.value.productNo }
])

async function calc() {
  if (!detail.value) return
  const data = await orderApi.preview({
    productId: p.value.id,
    mode: mode.value,
    days: mode.value === 'RENT' ? days.value : undefined
  })
  Object.assign(price, data)
}

function openConfirm() {
  if (!store.isLogin) {
    ElMessage.warning('请先登录再下单')
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  confirmVisible.value = true
}

async function submit(andPay) {
  submitting.value = true
  try {
    const orderId = await orderApi.create({
      productId: p.value.id,
      mode: mode.value,
      days: mode.value === 'RENT' ? days.value : 0
    })
    if (andPay) {
      await orderApi.pay(orderId)
      ElMessage.success('支付成功，资金已进入平台托管')
    } else {
      ElMessage.success('订单已创建，请在订单列表完成支付')
    }
    confirmVisible.value = false
    router.push('/orders/' + orderId)
  } catch (e) {
    /* 已提示 */
  } finally {
    submitting.value = false
  }
}

watch([mode, days], calc)

onMounted(async () => {
  loading.value = true
  try {
    const data = await publicApi.product(route.params.id)
    detail.value = data
    mode.value = data.product.type === 'RENT' ? 'RENT' : 'SALE'
    const cfg = await publicApi.config()
    config.value = cfg
    await calc()
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.layout {
  display: grid;
  grid-template-columns: 1.6fr 0.9fr;
  gap: 18px;
  align-items: start;
}

.left {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.banner {
  height: 128px;
  border-radius: var(--r);
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 0 24px;
  position: relative;
  overflow: hidden;
}

.banner::after {
  content: '';
  position: absolute;
  inset: 0;
  background: repeating-linear-gradient(90deg, rgba(255, 255, 255, 0.05) 0 1px, transparent 1px 10px);
}

.mk {
  font-family: var(--mono);
  font-size: 40px;
  font-weight: 700;
  color: rgba(255, 255, 255, 0.95);
  letter-spacing: 0.06em;
}

.banner-info {
  display: flex;
  gap: 8px;
  margin-left: auto;
  position: relative;
  z-index: 1;
}

.title {
  font-size: 21px;
  margin: 0 0 16px;
  line-height: 1.45;
}

.attrs {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 12px 18px;
  padding: 16px 0;
  border-top: 1px solid var(--line);
  border-bottom: 1px solid var(--line);
}

.attr span {
  display: block;
  font-size: 11.5px;
  color: var(--dim);
}

.attr b {
  font-size: 13px;
  font-weight: 500;
}

.desc-title {
  margin: 16px 0 6px;
  font-size: 13px;
  color: var(--mut);
}

.desc {
  color: #c3cbdb;
  line-height: 1.9;
  font-size: 13.5px;
  margin: 0;
}

.safety {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 10px;
  margin-top: 18px;
}

.s-item {
  background: var(--card-2);
  border: 1px solid var(--line);
  border-radius: 10px;
  padding: 10px 12px;
}

.s-item b {
  display: block;
  font-size: 12.5px;
  color: var(--acc);
}

.s-item span {
  font-size: 11.5px;
  color: var(--mut);
}

.sec-h {
  margin: 0 0 12px;
  font-size: 14px;
}

.seller-row {
  display: flex;
  align-items: center;
  gap: 12px;
}

.savatar {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  background: var(--card-3);
  border: 1px solid var(--line-2);
  display: grid;
  place-items: center;
  color: var(--acc);
  font-size: 14px;
}

.sname {
  font-size: 14px;
  font-weight: 600;
}

.review {
  padding: 12px 0;
  border-top: 1px solid var(--line);
}

.rv-head {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 12.5px;
}

.stars {
  color: var(--warn);
  font-size: 11px;
}

.rv-txt {
  margin: 6px 0;
  font-size: 13px;
  color: #c3cbdb;
  line-height: 1.7;
}

.rv-tags {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}

.rv-reply {
  margin-top: 8px;
  font-size: 12.5px;
  color: var(--mut);
  background: var(--card-2);
  border-left: 2px solid var(--line-2);
  padding: 7px 10px;
  border-radius: 6px;
}

.buybox {
  position: sticky;
  top: 82px;
}

.mode-tabs {
  display: flex;
  gap: 6px;
  margin-bottom: 14px;
}

.mode-tabs button {
  flex: 1;
  padding: 8px;
  font-size: 13px;
  border-radius: 9px;
  border: 1px solid var(--line);
  background: var(--card-2);
  color: var(--mut);
}

.mode-tabs button.on {
  color: var(--acc);
  border-color: rgba(191, 242, 100, 0.4);
  background: var(--acc-dim);
}

.price-row {
  display: flex;
  align-items: baseline;
  gap: 8px;
}

.big {
  font-family: var(--mono);
  font-size: 30px;
  font-weight: 700;
  color: var(--acc);
}

.days {
  margin: 14px 0;
}

.day-chips {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}

.day-chips button {
  padding: 5px 11px;
  font-size: 12.5px;
  border-radius: 8px;
  border: 1px solid var(--line-2);
  color: var(--mut);
}

.day-chips button.on {
  color: var(--acc);
  border-color: rgba(191, 242, 100, 0.45);
  background: var(--acc-dim);
}

.calc {
  border-top: 1px solid var(--line);
  padding-top: 12px;
  margin-top: 12px;
}

.c-row {
  display: flex;
  justify-content: space-between;
  font-size: 13px;
  color: var(--mut);
  padding: 5px 0;
}

.c-row b {
  color: var(--txt);
  font-family: var(--mono);
  font-weight: 600;
}

.c-row.total {
  border-top: 1px dashed var(--line-2);
  margin-top: 6px;
  padding-top: 10px;
}

.c-row.total b {
  color: var(--acc);
  font-size: 18px;
}

.c-tip {
  font-size: 11.5px;
  color: var(--dim);
  line-height: 1.7;
  margin-top: 8px;
}

.buy {
  width: 100%;
  margin-top: 16px;
}

.confirm .cf-title {
  font-size: 14px;
  font-weight: 600;
  margin-bottom: 10px;
}

@media (max-width: 980px) {
  .layout {
    grid-template-columns: 1fr;
  }
  .attrs {
    grid-template-columns: repeat(2, 1fr);
  }
  .buybox {
    position: static;
  }
}
</style>
