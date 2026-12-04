<template>
  <div>
    <div class="vx-between" style="margin-bottom: 14px">
      <div>
        <h2 class="vx-title">纠纷工单</h2>
      </div>
      <el-radio-group v-model="state" size="small" @change="load">
        <el-radio-button value="SELLER_REPLY">等待答辩</el-radio-button>
        <el-radio-button value="JUDGING">待裁决</el-radio-button>
        <el-radio-button value="DONE">已裁决</el-radio-button>
        <el-radio-button value="ALL">全部</el-radio-button>
      </el-radio-group>
    </div>

    <div v-loading="loading" class="list">
      <div v-for="d in list" :key="d.id" class="card">
        <div class="vx-between">
          <div class="vx-row" style="gap: 10px; flex-wrap: wrap">
            <span class="vx-mono">{{ d.disputeNo }}</span>
            <span class="vx-tag" :class="stateConf(d.state).type">{{ stateConf(d.state).text }}</span>
            <span class="vx-tiny vx-dim">
              买家 {{ d.buyerName }} · 卖家 {{ d.sellerName }} · 订单 {{ d.orderNo }}
            </span>
          </div>
          <span class="vx-tiny" :class="d.state !== 'DONE' ? 'warn' : 'vx-dim'">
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

        <div class="grid-info">
          <div><span>订单金额</span><b>{{ money(d.order?.totalAmount) }}</b></div>
          <div><span>卖家应得</span><b>{{ money(d.order?.sellerIncome) }}</b></div>
          <div><span>平台服务费</span><b>{{ money(d.order?.feeAmount) }}</b></div>
        </div>

        <div v-if="d.sellerReply" class="reply">
          <div class="vx-tiny vx-dim">卖家答辩（{{ dt(d.replyAt) }}）</div>
          {{ d.sellerReply }}
        </div>
        <div v-else class="vx-tiny vx-dim" style="margin-top: 10px">卖家尚未答辩，可等答辩或直接裁决</div>

        <div v-if="d.state === 'DONE'" class="verdict">
          裁决结果：{{ verdictText(d.verdict) }}
          <template v-if="d.refundAmount"> · 退款 {{ money(d.refundAmount) }}</template>
          <div v-if="d.adminNote" class="vx-tiny vx-dim">说明：{{ d.adminNote }}</div>
        </div>

        <div class="ops">
          <el-button v-if="d.state !== 'DONE'" type="primary" size="small" @click="openJudge(d)">
            作出裁决
          </el-button>
        </div>
      </div>
      <div v-if="!loading && list.length === 0" class="vx-empty">当前没有纠纷工单</div>
    </div>

    <el-dialog v-model="judgeVisible" title="裁决纠纷" width="520px">
      <div v-if="current?.order" class="vx-tiny vx-mut" style="margin-bottom: 12px">
        订单实付 {{ money(current.order.totalAmount) }} · 卖家应得 {{ money(current.order.sellerIncome) }}
      </div>
      <el-form label-position="top">
        <el-form-item label="裁决结果">
          <el-radio-group v-model="form.verdict">
            <el-radio-button value="FULL_REFUND">全额退款</el-radio-button>
            <el-radio-button value="PART_REFUND">部分退款</el-radio-button>
            <el-radio-button value="REJECT">驳回申诉</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="form.verdict === 'PART_REFUND'" label="退款金额（元）">
          <el-input-number
            v-model="form.refundAmount"
            :min="1"
            :max="(current?.order?.totalAmount || 1) - 1"
            :step="10"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="裁决说明（双方可见）">
          <el-input v-model="form.note" type="textarea" :rows="3" placeholder="说明裁决依据，便于双方理解" />
        </el-form-item>
      </el-form>
      <div class="preview">
        <div class="vx-tiny vx-dim">资金处置预览</div>
        <div>{{ previewText }}</div>
      </div>
      <template #footer>
        <el-button @click="judgeVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="doJudge">确认裁决</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { adminApi } from '@/api'
import { money, dt, remainText, DISPUTE_STATE } from '@/utils/format'

const state = ref('JUDGING')
const list = ref([])
const loading = ref(false)
const saving = ref(false)
const judgeVisible = ref(false)
const current = ref(null)
const form = reactive({ verdict: 'FULL_REFUND', refundAmount: 0, note: '' })

function stateConf(s) {
  return DISPUTE_STATE[s] || { text: s, type: '' }
}

function verdictText(v) {
  return { FULL_REFUND: '全额退款', PART_REFUND: '部分退款', REJECT: '驳回申诉' }[v] || v
}

const previewText = computed(() => {
  const o = current.value?.order
  if (!o) return ''
  if (form.verdict === 'FULL_REFUND') {
    return `买家全额退款 ${money(o.totalAmount)}；卖家该订单收入清零，若已提现则记为欠款。`
  }
  if (form.verdict === 'PART_REFUND') {
    const refund = form.refundAmount || 0
    const feeRefund = o.totalAmount ? (o.feeAmount * refund) / o.totalAmount : 0
    const sellerBear = refund - feeRefund
    const remain = o.sellerIncome - sellerBear
    return `买家退回 ${money(refund)}（其中退还服务费 ${money(feeRefund)}）；
            卖家承担 ${money(sellerBear)}，最终应得 ${money(Math.max(0, remain))}${remain < 0 ? '，差额记欠款' : '，重新进入售后期'}。`
  }
  return `驳回申诉，卖家应得 ${money(o.sellerIncome)} 解冻并重新进入售后期。`
})

async function load() {
  loading.value = true
  try {
    list.value = await adminApi.disputes(state.value === 'ALL' ? undefined : state.value)
  } finally {
    loading.value = false
  }
}

function openJudge(d) {
  current.value = d
  form.verdict = 'FULL_REFUND'
  form.refundAmount = d.order ? Math.round(d.order.totalAmount / 2) : 0
  form.note = ''
  judgeVisible.value = true
}

async function doJudge() {
  saving.value = true
  try {
    await adminApi.judge(current.value.id, {
      verdict: form.verdict,
      refundAmount: form.verdict === 'PART_REFUND' ? form.refundAmount : 0,
      note: form.note
    })
    ElMessage.success('裁决完成，资金已处置')
    judgeVisible.value = false
    await load()
  } finally {
    saving.value = false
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
  width: 78px;
  height: 78px;
  border-radius: 8px;
}

.grid-info {
  display: flex;
  gap: 28px;
  margin-top: 12px;
  padding: 10px 12px;
  background: var(--card-2);
  border: 1px solid var(--line);
  border-radius: 9px;
}

.grid-info span {
  font-size: 11.5px;
  color: var(--dim);
  display: block;
}

.grid-info b {
  font-family: var(--mono);
  font-size: 14px;
}

.reply {
  margin-top: 10px;
  font-size: 12.5px;
  color: var(--mut);
  background: var(--card-2);
  border-left: 2px solid var(--line-2);
  padding: 9px 11px;
  border-radius: 6px;
  line-height: 1.8;
}

.verdict {
  margin-top: 10px;
  font-size: 13px;
  color: var(--acc);
  background: var(--acc-dim);
  border-radius: 8px;
  padding: 9px 11px;
}

.ops {
  margin-top: 12px;
  display: flex;
  justify-content: flex-end;
}

.preview {
  margin-top: 6px;
  font-size: 12.5px;
  color: var(--mut);
  background: var(--card-2);
  border: 1px dashed var(--line-2);
  border-radius: 9px;
  padding: 10px 12px;
  line-height: 1.8;
  white-space: pre-line;
}
</style>
