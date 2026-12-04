<template>
  <div class="vx-page">
    <div class="vx-sec">Disputes</div>
    <h1 class="vx-title">纠纷答辩</h1>
    <p class="vx-tiny vx-dim" style="margin-bottom: 16px">收到申诉后 48 小时内答辩，逾期视为放弃。</p>

    <div v-loading="loading" class="list">
      <div v-for="d in list" :key="d.id" class="card">
        <div class="vx-between">
          <div class="vx-row" style="gap: 10px">
            <span class="vx-mono">{{ d.disputeNo }}</span>
            <span class="vx-tag" :class="stateConf(d.state).type">{{ stateConf(d.state).text }}</span>
            <span class="vx-tiny vx-dim">买家 {{ d.buyerName }}</span>
          </div>
          <span class="vx-tiny" :class="d.state === 'SELLER_REPLY' ? 'warn' : 'vx-dim'">
            {{ d.state === 'SELLER_REPLY' ? '答辩截止 ' + remainText(d.replyDeadline) : dt(d.createdAt) }}
          </span>
        </div>

        <div class="reason">{{ d.reason }}</div>
        <div class="desc">{{ d.description }}</div>

        <div v-if="d.evidences?.length" class="evi-list">
          <el-image
            v-for="e in d.evidences.filter((x) => x.type === 'IMAGE')"
            :key="e.id"
            :src="e.url"
            :preview-src-list="d.evidences.filter((x) => x.type === 'IMAGE').map((x) => x.url)"
            fit="cover"
            class="evi"
          />
        </div>

        <div v-if="d.order" class="order-line">
          订单 {{ d.order.orderNo }} · {{ d.order.titleSnapshot }} · 实付 {{ money(d.order.totalAmount) }}
        </div>

        <div v-if="d.sellerReply" class="reply">我的答辩：{{ d.sellerReply }}</div>

        <div v-if="d.state === 'DONE'" class="verdict">
          裁决：{{ verdictText(d.verdict) }}
          <template v-if="d.refundAmount"> · 退款 {{ money(d.refundAmount) }}</template>
          <div v-if="d.adminNote" class="vx-tiny vx-dim">平台说明：{{ d.adminNote }}</div>
        </div>

        <div class="foot">
          <el-button size="small" @click="$router.push('/seller/orders/' + d.orderId)">查看订单</el-button>
          <el-button
            v-if="d.state === 'SELLER_REPLY'"
            type="primary"
            size="small"
            @click="openReply(d)"
          >
            提交答辩
          </el-button>
        </div>
      </div>
      <div v-if="!loading && list.length === 0" class="vx-empty">没有纠纷，交易很顺利</div>
    </div>

    <el-dialog v-model="replyVisible" title="提交答辩" width="520px">
      <div class="vx-tiny vx-mut" style="margin-bottom: 8px">快捷短语：</div>
      <div class="quick">
        <button v-for="q in quicks" :key="q" @click="replyText = q">{{ q }}</button>
      </div>
      <el-input v-model="replyText" type="textarea" :rows="4" placeholder="说明交付情况、是否协助改密、买家是否成功登录等" />
      <template #footer>
        <el-button @click="replyVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="doReply">提交答辩</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { disputeApi } from '@/api'
import { money, dt, remainText, DISPUTE_STATE } from '@/utils/format'

const list = ref([])
const loading = ref(false)
const saving = ref(false)
const replyVisible = ref(false)
const replyText = ref('')
const current = ref(null)

const quicks = ['已按约定协助改密', '买家已成功登录并验收', '可提供交付录屏', '账号交付时状态正常']

function stateConf(s) {
  return DISPUTE_STATE[s] || { text: s, type: '' }
}

function verdictText(v) {
  return { FULL_REFUND: '全额退款', PART_REFUND: '部分退款', REJECT: '驳回申诉' }[v] || v
}

function openReply(d) {
  current.value = d
  replyText.value = ''
  replyVisible.value = true
}

async function doReply() {
  if (!replyText.value.trim()) {
    ElMessage.warning('请填写答辩内容')
    return
  }
  saving.value = true
  try {
    await disputeApi.reply(current.value.id, replyText.value)
    ElMessage.success('答辩已提交，等待平台裁决')
    replyVisible.value = false
    await load()
  } finally {
    saving.value = false
  }
}

async function load() {
  loading.value = true
  try {
    list.value = await disputeApi.seller()
  } finally {
    loading.value = false
  }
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

.warn {
  color: var(--warn);
}

.reason {
  font-size: 14.5px;
  font-weight: 600;
  margin: 12px 0 4px;
}

.desc {
  font-size: 13px;
  color: var(--mut);
  line-height: 1.75;
}

.evi-list {
  display: flex;
  gap: 8px;
  margin-top: 10px;
  flex-wrap: wrap;
}

.evi {
  width: 76px;
  height: 76px;
  border-radius: 8px;
}

.order-line {
  margin-top: 10px;
  font-size: 12px;
  color: var(--dim);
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
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}

.quick {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
  margin-bottom: 10px;
}

.quick button {
  font-size: 12px;
  padding: 5px 10px;
  border-radius: 8px;
  border: 1px solid var(--line-2);
  color: var(--mut);
  background: var(--card-2);
}

.quick button:hover {
  color: var(--acc);
  border-color: rgba(191, 242, 100, 0.4);
}
</style>
