<template>
  <div class="vx-page">
    <div class="vx-between" style="margin-bottom: 16px">
      <div>
        <div class="vx-sec">My accounts</div>
        <h1 class="vx-title">我的商品</h1>
      </div>
      <el-button type="primary" @click="$router.push('/seller/publish')">＋ 发布账号</el-button>
    </div>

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
      <div v-for="p in filtered" :key="p.id" class="item">
        <div class="thumb" :style="gameStyle(p.game)">{{ gameMark(p.game) }}</div>
        <div class="main">
          <div class="vx-row" style="gap: 10px">
            <span class="title">{{ p.title }}</span>
            <span class="vx-tag" :class="prodConf(p.status).type">{{ prodConf(p.status).text }}</span>
          </div>
          <div class="meta">
            <span>{{ p.game }} · {{ p.server }}</span>
            <span class="vx-mono">{{ priceText(p) }}</span>
            <span>{{ p.viewCount }} 浏览</span>
            <span>{{ p.tradeCount }} 成交</span>
            <span>{{ dt(p.updatedAt || p.createdAt) }}</span>
          </div>
          <div v-if="p.status === 'REJECTED' && p.rejectReason" class="reject">
            驳回理由：{{ p.rejectReason }}
          </div>
          <div v-if="p.status === 'PENDING'" class="pending-tip">正在等待管理员审核，通过后自动上架</div>
        </div>
        <div class="ops">
          <el-button size="small" @click="$router.push('/product/' + p.id)">预览</el-button>
          <el-button
            v-if="['ON_SALE', 'REJECTED', 'OFF_SHELF', 'PAUSED'].includes(p.status)"
            size="small"
            @click="$router.push('/seller/publish/' + p.id)"
          >
            编辑
          </el-button>
          <el-button v-if="p.status === 'ON_SALE'" size="small" @click="off(p)">下架</el-button>
          <el-button
            v-if="['OFF_SHELF', 'PAUSED'].includes(p.status)"
            size="small"
            type="primary"
            @click="on(p)"
          >
            上架
          </el-button>
        </div>
      </div>
      <div v-if="!loading && filtered.length === 0" class="vx-empty">
        这里还没有商品，点右上角发布一个吧
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { productApi } from '@/api'
import { priceText, dt, gameStyle, gameMark, PRODUCT_STATUS } from '@/utils/format'

const tabs = [
  { value: 'ALL', label: '全部' },
  { value: 'ON_SALE', label: '在售' },
  { value: 'PENDING', label: '待审核' },
  { value: 'REJECTED', label: '审核驳回' },
  { value: 'TRADING', label: '交易中' },
  { value: 'OFF_SHELF', label: '已下架' },
  { value: 'SOLD', label: '已售出' }
]

const status = ref('ALL')
const list = ref([])
const loading = ref(false)

const filtered = computed(() =>
  status.value === 'ALL' ? list.value : list.value.filter((p) => p.status === status.value)
)

function prodConf(s) {
  return PRODUCT_STATUS[s] || { text: s, type: '' }
}

async function load() {
  loading.value = true
  try {
    list.value = await productApi.my('ALL')
  } finally {
    loading.value = false
  }
}

async function off(p) {
  await ElMessageBox.confirm('下架后买家将看不到该商品，可以随时重新上架。', '下架商品')
  await productApi.off(p.id)
  ElMessage.success('已下架')
  load()
}

async function on(p) {
  await productApi.on(p.id)
  ElMessage.success('已重新上架')
  load()
}

onMounted(load)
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
}

.thumb {
  width: 54px;
  height: 54px;
  border-radius: 10px;
  display: grid;
  place-items: center;
  font-family: var(--mono);
  font-weight: 700;
  color: #fff;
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
  margin-top: 4px;
  flex-wrap: wrap;
}

.reject {
  margin-top: 6px;
  font-size: 12px;
  color: var(--danger);
  background: rgba(255, 95, 109, 0.08);
  border-radius: 6px;
  padding: 5px 9px;
  display: inline-block;
}

.pending-tip {
  margin-top: 6px;
  font-size: 12px;
  color: var(--warn);
}

.ops {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
  justify-content: flex-end;
}
</style>
