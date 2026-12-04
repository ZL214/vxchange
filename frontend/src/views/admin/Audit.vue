<template>
  <div>
    <div class="vx-between" style="margin-bottom: 14px">
      <div>
        <h2 class="vx-title">商品审核</h2>
      </div>
      <el-radio-group v-model="status" size="small" @change="load">
        <el-radio-button value="PENDING">待审核</el-radio-button>
        <el-radio-button value="ON_SALE">在售</el-radio-button>
        <el-radio-button value="REJECTED">已驳回</el-radio-button>
        <el-radio-button value="OFF_SHELF">已下架</el-radio-button>
      </el-radio-group>
    </div>

    <div v-loading="loading" class="list">
      <div v-for="item in list" :key="item.product.id" class="card">
        <div class="head">
          <div class="thumb" :style="gameStyle(item.product.game)">
            {{ gameMark(item.product.game) }}
          </div>
          <div class="main">
            <div class="vx-row" style="gap: 8px; flex-wrap: wrap">
              <span class="title">{{ item.product.title }}</span>
              <span class="vx-tag" :class="prodConf(item.product.status).type">
                {{ prodConf(item.product.status).text }}
              </span>
            </div>
            <div class="meta">
              <span>{{ item.product.game }} · {{ item.product.server }}</span>
              <span>{{ priceText(item.product) }}</span>
              <span>卖家 {{ item.sellerName }}</span>
              <span>浏览 {{ item.product.viewCount }}</span>
              <span class="vx-mono">{{ item.product.productNo }}</span>
            </div>
            <div class="attrs">
              <span>{{ item.product.level }}</span>
              <span>{{ item.product.rankName }}</span>
              <span>{{ item.product.heroes }} 英雄</span>
              <span>{{ item.product.skins }} 皮肤</span>
              <span>{{ item.product.bindInfo }}</span>
              <span>{{ item.product.banInfo }}</span>
            </div>
            <div class="desc">{{ item.product.description }}</div>
            <div v-if="item.product.rejectReason" class="reject">
              当前驳回理由：{{ item.product.rejectReason }}
            </div>
          </div>
        </div>

        <div class="history">
          <span class="vx-tiny vx-dim">审核记录：</span>
          <span v-for="(h, i) in item.auditHistory" :key="i" class="h-item">{{ h }}</span>
        </div>

        <div class="ops">
          <el-button size="small" @click="preview(item.product.id)">查看详情</el-button>
          <template v-if="item.product.status === 'PENDING' || item.product.status === 'REJECTED'">
            <el-button size="small" type="primary" @click="approve(item)">审核通过</el-button>
            <el-button size="small" type="danger" plain @click="openReject(item)">驳回</el-button>
          </template>
          <el-button
            v-if="item.product.status === 'ON_SALE'"
            size="small"
            type="warning"
            plain
            @click="forceOff(item)"
          >
            强制下架
          </el-button>
        </div>
      </div>
      <div v-if="!loading && list.length === 0" class="vx-empty">当前没有需要处理的商品</div>
    </div>

    <el-dialog v-model="rejectVisible" title="驳回商品" width="440px">
      <div class="vx-tiny vx-mut" style="margin-bottom: 8px">常见驳回理由：</div>
      <div class="reasons">
        <button v-for="r in reasons" :key="r" @click="reason = r">{{ r }}</button>
      </div>
      <el-input v-model="reason" type="textarea" :rows="3" placeholder="填写驳回理由，卖家会看到" />
      <template #footer>
        <el-button @click="rejectVisible = false">取消</el-button>
        <el-button type="danger" :loading="saving" @click="doReject">确认驳回</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { adminApi } from '@/api'
import { priceText, gameStyle, gameMark, PRODUCT_STATUS } from '@/utils/format'

const router = useRouter()
const status = ref('PENDING')
const list = ref([])
const loading = ref(false)
const saving = ref(false)
const rejectVisible = ref(false)
const reason = ref('')
const current = ref(null)

const reasons = [
  '账号信息不完整 / 与实际不符',
  '价格明显偏离市场价',
  '疑似账号来源不明',
  '截图与描述不一致',
  '其他'
]

function prodConf(s) {
  return PRODUCT_STATUS[s] || { text: s, type: '' }
}

async function load() {
  loading.value = true
  try {
    list.value = await adminApi.products(status.value)
  } finally {
    loading.value = false
  }
}

function preview(id) {
  router.push('/product/' + id)
}

async function approve(item) {
  await adminApi.approve(item.product.id)
  ElMessage.success('已审核通过并上架')
  load()
}

function openReject(item) {
  current.value = item
  reason.value = ''
  rejectVisible.value = true
}

async function doReject() {
  if (!reason.value.trim()) {
    ElMessage.warning('请填写驳回理由')
    return
  }
  saving.value = true
  try {
    await adminApi.reject(current.value.product.id, reason.value)
    ElMessage.success('已驳回')
    rejectVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function forceOff(item) {
  await adminApi.offShelf(item.product.id, '平台审核下架')
  ElMessage.success('已强制下架')
  load()
}

onMounted(load)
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

.head {
  display: flex;
  gap: 14px;
}

.thumb {
  width: 62px;
  height: 62px;
  border-radius: 10px;
  display: grid;
  place-items: center;
  color: #fff;
  font-family: var(--mono);
  font-weight: 700;
  flex-shrink: 0;
}

.main {
  flex: 1;
  min-width: 0;
}

.title {
  font-size: 14.5px;
  font-weight: 600;
}

.meta,
.attrs {
  display: flex;
  gap: 14px;
  flex-wrap: wrap;
  font-size: 11.5px;
  color: var(--dim);
  margin-top: 5px;
}

.attrs span {
  border: 1px solid var(--line);
  padding: 1px 7px;
  border-radius: 6px;
  color: var(--mut);
}

.desc {
  font-size: 12.5px;
  color: var(--mut);
  line-height: 1.7;
  margin-top: 8px;
}

.reject {
  margin-top: 8px;
  font-size: 12px;
  color: var(--danger);
}

.history {
  margin-top: 12px;
  padding-top: 10px;
  border-top: 1px dashed var(--line);
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  font-size: 11.5px;
  color: var(--dim);
}

.h-item {
  background: var(--card-2);
  border-radius: 6px;
  padding: 2px 8px;
}

.ops {
  margin-top: 12px;
  display: flex;
  gap: 8px;
  justify-content: flex-end;
}

.reasons {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
  margin-bottom: 10px;
}

.reasons button {
  font-size: 12px;
  padding: 5px 10px;
  border-radius: 8px;
  border: 1px solid var(--line-2);
  color: var(--mut);
  background: var(--card-2);
}

.reasons button:hover {
  color: var(--acc);
  border-color: rgba(191, 242, 100, 0.4);
}
</style>
