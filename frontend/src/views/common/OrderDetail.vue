<template>
  <div v-loading="loading" class="vx-page">
    <div v-if="order" class="head vx-between">
      <div class="vx-row" style="gap: 14px">
        <button class="back" @click="goBack">←</button>
        <div>
          <div class="vx-row" style="gap: 10px">
            <span class="vx-mono order-no">{{ order.orderNo }}</span>
            <span class="vx-tag" :class="st.type">{{ st.text }}</span>
          </div>
          <div class="vx-tiny vx-dim">下单时间 {{ dtFull(order.createdAt) }}</div>
        </div>
      </div>
      <div class="vx-tiny vx-dim">{{ isBuyer ? '买家视角' : isSeller ? '卖家视角' : '管理视角' }}</div>
    </div>

    <div v-if="order" class="layout">
      <div class="left">
        <!-- 交易进度 -->
        <div class="vx-card">
          <div class="steps">
            <div v-for="(s, i) in steps" :key="s" class="step" :class="{ done: i <= stepIndex, now: i === stepIndex }">
              <i></i>
              <span>{{ s }}</span>
            </div>
          </div>
          <div class="product">
            <div class="p-thumb" :style="gameStyle(order.gameSnapshot)">
              {{ gameMark(order.gameSnapshot) }}
            </div>
            <div class="p-main">
              <div class="p-title">{{ order.titleSnapshot }}</div>
              <div class="vx-tiny vx-dim">
                {{ order.serverSnapshot }} · {{ order.mode === 'RENT' ? '租用 ' + order.days + ' 天' : '整号购买' }}
              </div>
            </div>
            <div class="p-price">{{ money(order.totalAmount) }}</div>
          </div>
          <div class="hint">{{ statusHint }}</div>
        </div>

        <!-- 账号信息 -->
        <div v-if="account" class="vx-card">
          <div class="vx-between" style="margin-bottom: 10px">
            <h3 class="sec-h">账号信息</h3>
            <span class="vx-tag" :class="account.visible ? 'ok' : ''">
              {{ account.visible ? '验收期内可见' : '已隐藏' }}
            </span>
          </div>
          <template v-if="account.visible">
            <div class="acc-row">
              <span>账号</span>
              <b class="vx-mono">{{ account.accountUser }}</b>
              <el-button size="small" link @click="copy(account.accountUser)">复制</el-button>
            </div>
            <div class="acc-row">
              <span>密码</span>
              <b class="vx-mono">{{ account.accountPwd }}</b>
              <el-button size="small" link @click="copy(account.accountPwd)">复制</el-button>
            </div>
            <div v-if="account.note" class="acc-note">卖家留言：{{ account.note }}</div>
            <div class="vx-tiny vx-dim" style="margin-top: 8px">
              账号密码加密存储，你的每次查看都会记录日志
            </div>
          </template>
          <div v-else class="vx-dim vx-tiny">{{ account.tip || '交易结束后账号信息自动隐藏' }}</div>
        </div>

        <!-- 纠纷 -->
        <div v-if="dispute" class="vx-card">
          <div class="vx-between" style="margin-bottom: 10px">
            <h3 class="sec-h">纠纷工单 {{ dispute.disputeNo }}</h3>
            <span class="vx-tag" :class="disputeConf.type">{{ disputeConf.text }}</span>
          </div>
          <div class="d-row"><span>申诉原因</span><b>{{ dispute.reason }}</b></div>
          <div class="d-row"><span>问题说明</span><b>{{ dispute.description }}</b></div>
          <div v-if="dispute.sellerReply" class="d-row">
            <span>卖家答辩</span><b>{{ dispute.sellerReply }}</b>
          </div>
          <div v-if="dispute.state !== 'DONE' && dispute.replyDeadline" class="d-row">
            <span>答辩截止</span><b>{{ dtFull(dispute.replyDeadline) }}（{{ remainText(dispute.replyDeadline) }}）</b>
          </div>
          <div v-if="dispute.state === 'DONE'" class="d-row">
            <span>裁决结果</span>
            <b>{{ verdictText(dispute.verdict) }}<template v-if="dispute.refundAmount"> · 退款 {{ money(dispute.refundAmount) }}</template></b>
          </div>
          <div v-if="dispute.adminNote" class="d-row"><span>平台说明</span><b>{{ dispute.adminNote }}</b></div>
          <div v-if="dispute.evidences?.length" class="evidences">
            <el-image
              v-for="e in dispute.evidences.filter((x) => x.type === 'IMAGE')"
              :key="e.id"
              :src="e.url"
              :preview-src-list="dispute.evidences.filter((x) => x.type === 'IMAGE').map((x) => x.url)"
              fit="cover"
              class="evi"
            />
          </div>
          <el-button
            v-if="isSeller && dispute.state === 'SELLER_REPLY'"
            type="warning"
            size="small"
            style="margin-top: 12px"
            @click="$router.push('/seller/disputes')"
          >
            去答辩
          </el-button>
        </div>

        <!-- 动态 -->
        <div class="vx-card">
          <h3 class="sec-h">订单动态</h3>
          <div class="timeline">
            <div v-for="(t, i) in timeline" :key="i" class="tl-item" :class="{ off: !t.happened }">
              <i></i>
              <div>
                <div class="tl-text">{{ t.text }}</div>
                <div class="vx-tiny vx-dim">{{ dt(t.createdAt) }}</div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <div class="right">
        <div class="vx-card">
          <h3 class="sec-h">金额明细</h3>
          <div class="c-row"><span>订单总额</span><b>{{ money(order.totalAmount) }}</b></div>
          <div v-if="order.mode === 'RENT'" class="c-row"><span>其中租金</span><b>{{ money(order.rentAmount) }}</b></div>
          <div v-if="order.mode === 'RENT'" class="c-row"><span>其中押金</span><b>{{ money(order.depositAmount) }}</b></div>
          <div class="c-row"><span>平台服务费（{{ order.feeRate }}%）</span><b>{{ money(order.feeAmount) }}</b></div>
          <div class="c-row total"><span>卖家应得</span><b>{{ money(order.sellerIncome) }}</b></div>
          <div v-if="order.refundAmount > 0" class="c-row refund">
            <span>已退款</span><b>{{ money(order.refundAmount) }}</b>
          </div>
          <div v-if="order.refundReason" class="vx-tiny vx-dim" style="margin-top: 6px">
            {{ order.refundReason }}
          </div>
        </div>

        <div class="vx-card">
          <h3 class="sec-h">交易双方</h3>
          <div class="party"><span>买家</span><b>{{ order.buyerName }}</b></div>
          <div class="party"><span>卖家</span><b>{{ order.sellerName }}</b></div>
        </div>

        <div class="vx-card actions">
          <h3 class="sec-h">可执行操作</h3>

          <el-button v-if="isBuyer && order.status === 'TO_PAY'" type="primary" class="full" @click="pay">
            立即支付 {{ money(order.totalAmount) }}
          </el-button>
          <el-button
            v-if="isBuyer && (order.status === 'TO_PAY' || order.status === 'TO_DELIVER')"
            class="full"
            @click="cancel"
          >
            取消订单
          </el-button>

          <el-button v-if="isBuyer && order.status === 'TO_ACCEPT'" type="primary" class="full" @click="confirmAccept">
            确认收货并结算
          </el-button>
          <el-button v-if="isBuyer && order.status === 'RENTING'" type="primary" class="full" @click="finishRent">
            提前结束租期
          </el-button>

          <el-button v-if="isSeller && order.status === 'TO_DELIVER'" type="primary" class="full" @click="deliverVisible = true">
            录入账号并交付
          </el-button>
          <el-button v-if="isSeller && order.status === 'TO_DELIVER' && !order.extendUsed" class="full" @click="extend">
            申请延期 24 小时
          </el-button>

          <el-button
            v-if="isBuyer && order.canApplyAfterSale"
            class="full"
            :disabled="order.status === 'DISPUTE'"
            @click="disputeVisible = true"
          >
            申请售后 / 发起申诉
          </el-button>
          <el-button v-if="isBuyer && order.canReview" class="full" @click="reviewVisible = true">
            评价本次交易
          </el-button>

          <el-button class="full" @click="$router.push(order.status === 'DISPUTE' ? '/disputes' : backPath)">
            返回订单列表
          </el-button>

        </div>
      </div>
    </div>

    <!-- 交付弹窗 -->
    <el-dialog v-model="deliverVisible" title="录入账号并交付" width="460px">
      <el-alert
        type="warning"
        :closable="false"
        title="账号密码将加密保存，仅在买家验收期内可见"
        style="margin-bottom: 14px"
      />
      <el-form label-position="top">
        <el-form-item label="游戏账号">
          <el-input v-model="deliverForm.accountUser" placeholder="账号 / 手机号 / 邮箱" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="deliverForm.accountPwd" placeholder="初始密码" />
        </el-form-item>
        <el-form-item label="交付留言（选填）">
          <el-input v-model="deliverForm.note" type="textarea" :rows="2" placeholder="例如：已解绑邮箱，登录后请自行改密" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="deliverVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="doDeliver">确认交付</el-button>
      </template>
    </el-dialog>

    <!-- 申诉弹窗 -->
    <el-dialog v-model="disputeVisible" title="申请售后 / 发起申诉" width="520px">
      <el-alert
        type="warning"
        :closable="false"
        title="发起申诉后该订单资金将被冻结，卖家需在 48 小时内答辩"
        style="margin-bottom: 14px"
      />
      <el-form label-position="top">
        <el-form-item label="申诉原因">
          <el-select v-model="disputeForm.reason" placeholder="请选择" style="width: 100%">
            <el-option v-for="r in reasons" :key="r" :label="r" :value="r" />
          </el-select>
        </el-form-item>
        <el-form-item label="问题说明">
          <el-input v-model="disputeForm.description" type="textarea" :rows="4" placeholder="详细描述遇到的问题，便于平台裁决" />
        </el-form-item>
        <el-form-item label="举证截图（选填，可多张）">
          <el-upload
            list-type="picture-card"
            :http-request="uploadImage"
            :on-remove="removeImage"
            :file-list="[]"
            :limit="6"
          >
            <span style="font-size: 20px; color: var(--dim)">＋</span>
          </el-upload>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="disputeVisible = false">取消</el-button>
        <el-button type="warning" :loading="submitting" @click="submitDispute">提交申诉</el-button>
      </template>
    </el-dialog>

    <!-- 评价弹窗 -->
    <el-dialog v-model="reviewVisible" title="评价本次交易" width="480px">
      <el-form label-position="top">
        <el-form-item label="评分">
          <el-rate v-model="reviewForm.star" />
        </el-form-item>
        <el-form-item label="印象标签">
          <el-checkbox-group v-model="reviewForm.tags">
            <el-checkbox v-for="t in tagOptions" :key="t" :value="t">{{ t }}</el-checkbox>
          </el-checkbox-group>
        </el-form-item>
        <el-form-item label="评价内容">
          <el-input v-model="reviewForm.content" type="textarea" :rows="3" placeholder="说说这次交易的体验" />
        </el-form-item>
        <el-form-item>
          <el-checkbox v-model="reviewForm.anonymous">匿名评价</el-checkbox>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reviewVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitReview">提交评价</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { orderApi, disputeApi, reviewApi, uploadApi } from '@/api'
import { useUserStore } from '@/store/user'
import {
  money, dt, dtFull, remainText, gameStyle, gameMark,
  ORDER_STATUS, DISPUTE_STATE
} from '@/utils/format'

const route = useRoute()
const router = useRouter()
const store = useUserStore()

const loading = ref(false)
const submitting = ref(false)
const detail = ref(null)
const order = computed(() => detail.value?.order || null)
const account = computed(() => detail.value?.account || null)
const timeline = computed(() => detail.value?.timeline || [])
const dispute = computed(() => detail.value?.dispute || null)

const isBuyer = computed(() => order.value && store.user?.id === order.value.buyerId)
const isSeller = computed(() => order.value && store.user?.id === order.value.sellerId)
const backPath = computed(() => (isSeller.value ? '/seller/orders' : '/orders'))

const st = computed(() => ORDER_STATUS[order.value?.status] || { text: '', type: '' })
const disputeConf = computed(() => DISPUTE_STATE[dispute.value?.state] || { text: '', type: '' })

const steps = ['付款', '交付', '验收', '结算']
const stepIndex = computed(() => {
  const s = order.value?.status
  if (s === 'TO_PAY') return 0
  if (s === 'TO_DELIVER') return 1
  if (s === 'TO_ACCEPT' || s === 'RENTING') return 2
  if (s === 'COMPLETED' || s === 'DISPUTE' || s === 'REFUNDED') return 3
  return 0
})

const statusHint = computed(() => {
  const o = order.value
  if (!o) return ''
  if (o.status === 'TO_PAY') return '订单待支付，付款后资金进入平台托管'
  if (o.status === 'TO_DELIVER') return `已付款，等待卖家交付 · ${remainText(o.deliverDeadline)}`
  if (o.status === 'TO_ACCEPT') return `卖家已交付，请在验收期内登录验号 · ${remainText(o.acceptDeadline)}`
  if (o.status === 'RENTING') return `租赁中，租期结束自动结算 · ${remainText(o.rentEndAt)}`
  if (o.status === 'COMPLETED') return '交易完成，售后期内仍可发起申诉'
  if (o.status === 'DISPUTE') return '纠纷处理中，订单资金已冻结，等待平台裁决'
  if (o.status === 'CANCELLED') return o.cancelReason || '订单已取消'
  if (o.status === 'REFUNDED') return '已退款，款项原路退回买家'
  return ''
})

/* ---------------- 弹窗 ---------------- */
const deliverVisible = ref(false)
const deliverForm = reactive({ accountUser: '', accountPwd: '', note: '' })
const disputeVisible = ref(false)
const disputeForm = reactive({ reason: '', description: '', images: [] })
const reviewVisible = ref(false)
const reviewForm = reactive({ star: 5, tags: [], content: '', anonymous: false })

const reasons = [
  '账号被找回 / 无法登录',
  '账号信息与实际不符',
  '账号存在封禁记录',
  '卖家未按约定交付',
  '其他问题'
]
const tagOptions = ['描述相符', '交付迅速', '沟通顺畅', '账号安全', '性价比高']

/* ---------------- 数据 ---------------- */
async function load() {
  loading.value = true
  try {
    detail.value = await orderApi.detail(route.params.id)
  } catch (e) {
    router.push(backPath.value)
  } finally {
    loading.value = false
  }
}

function goBack() {
  router.push(backPath.value)
}

function copy(text) {
  navigator.clipboard?.writeText(text)
  ElMessage.success('已复制')
}

async function pay() {
  try {
    await ElMessageBox.confirm(
      `确认支付 ${money(order.value.totalAmount)}？资金将进入平台托管。`,
      '模拟支付',
      { confirmButtonText: '确认支付', cancelButtonText: '再想想' }
    )
    await orderApi.pay(order.value.id)
    ElMessage.success('支付成功，资金已托管')
    await load()
  } catch (e) {
    /* 取消 */
  }
}

async function cancel() {
  try {
    const { value } = await ElMessageBox.prompt('请填写取消原因（选填）', '取消订单', {
      confirmButtonText: '确认取消',
      cancelButtonText: '返回',
      inputPlaceholder: '买家主动取消'
    })
    await orderApi.cancel(order.value.id, value)
    ElMessage.success('订单已取消')
    await load()
  } catch (e) {
    /* 取消 */
  }
}

async function confirmAccept() {
  try {
    await ElMessageBox.confirm(
      '确认收货后，款项将结算给卖家（售后期 7 天，期内仍可申诉）。确定已经验号完毕？',
      '确认收货',
      { confirmButtonText: '确认收货', cancelButtonText: '再验一下', type: 'warning' }
    )
    await orderApi.confirm(order.value.id)
    ElMessage.success('已确认收货，交易完成')
    await load()
  } catch (e) {
    /* 取消 */
  }
}

async function finishRent() {
  try {
    await ElMessageBox.confirm('提前结束租期后，押金原路退回，租金按订单结算给卖家。', '结束租期', {
      confirmButtonText: '结束租期'
    })
    await orderApi.finishRent(order.value.id)
    ElMessage.success('租期已结束')
    await load()
  } catch (e) {
    /* 取消 */
  }
}

async function extend() {
  try {
    await ElMessageBox.confirm('延期只能申请一次，最长再延长 24 小时。', '申请延期交付', {
      confirmButtonText: '确认申请'
    })
    await orderApi.extend(order.value.id)
    ElMessage.success('已申请延期')
    await load()
  } catch (e) {
    /* 取消 */
  }
}

async function doDeliver() {
  if (!deliverForm.accountUser || !deliverForm.accountPwd) {
    ElMessage.warning('请填写账号和密码')
    return
  }
  submitting.value = true
  try {
    await orderApi.deliver(order.value.id, { ...deliverForm })
    ElMessage.success('交付成功，等待买家验收')
    deliverVisible.value = false
    await load()
  } catch (e) {
    /* 已提示 */
  } finally {
    submitting.value = false
  }
}

async function uploadImage(options) {
  try {
    const data = await uploadApi.image(options.file)
    disputeForm.images.push(data.url)
    ElMessage.success('上传成功')
  } catch (e) {
    /* 已提示 */
  }
}

function removeImage() {
  /* 简化：不处理删除，提交时只提交已上传成功的地址 */
}

async function submitDispute() {
  if (!disputeForm.reason || !disputeForm.description) {
    ElMessage.warning('请选择原因并填写问题说明')
    return
  }
  submitting.value = true
  try {
    await disputeApi.create(order.value.id, {
      reason: disputeForm.reason,
      description: disputeForm.description,
      images: disputeForm.images
    })
    ElMessage.success('申诉已提交，等待卖家答辩')
    disputeVisible.value = false
    await load()
  } catch (e) {
    /* 已提示 */
  } finally {
    submitting.value = false
  }
}

async function submitReview() {
  submitting.value = true
  try {
    await reviewApi.create(order.value.id, { ...reviewForm })
    ElMessage.success('评价成功，感谢反馈')
    reviewVisible.value = false
    await load()
  } catch (e) {
    /* 已提示 */
  } finally {
    submitting.value = false
  }
}

function verdictText(v) {
  return { FULL_REFUND: '全额退款', PART_REFUND: '部分退款', REJECT: '驳回申诉' }[v] || v
}

onMounted(load)
</script>

<style scoped>
.head {
  margin-bottom: 16px;
}

.back {
  width: 30px;
  height: 30px;
  border-radius: 8px;
  border: 1px solid var(--line-2);
  color: var(--mut);
  background: var(--card);
}

.order-no {
  font-size: 14px;
  color: var(--txt);
}

.layout {
  display: grid;
  grid-template-columns: 1.55fr 0.85fr;
  gap: 16px;
  align-items: start;
}

.left,
.right {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.steps {
  display: flex;
  gap: 8px;
  margin-bottom: 18px;
}

.step {
  flex: 1;
  text-align: center;
  position: relative;
  font-size: 12px;
  color: var(--dim);
}

.step i {
  display: block;
  height: 3px;
  border-radius: 3px;
  background: var(--line-2);
  margin-bottom: 8px;
}

.step.done {
  color: var(--mut);
}

.step.done i {
  background: rgba(191, 242, 100, 0.5);
}

.step.now {
  color: var(--acc);
}

.step.now i {
  background: var(--acc);
}

.product {
  display: flex;
  gap: 12px;
  align-items: center;
  padding: 12px 0;
  border-top: 1px solid var(--line);
}

.p-thumb {
  width: 52px;
  height: 52px;
  border-radius: 10px;
  display: grid;
  place-items: center;
  color: #fff;
  font-family: var(--mono);
  font-size: 13px;
  font-weight: 700;
}

.p-main {
  flex: 1;
  min-width: 0;
}

.p-title {
  font-size: 14px;
  font-weight: 600;
}

.p-price {
  font-family: var(--mono);
  color: var(--acc);
  font-size: 18px;
  font-weight: 700;
}

.hint {
  font-size: 12.5px;
  color: var(--mut);
  background: var(--card-2);
  border: 1px solid var(--line);
  border-radius: 9px;
  padding: 9px 12px;
}

.sec-h {
  margin: 0 0 10px;
  font-size: 13.5px;
}

.acc-row {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 7px 0;
  border-bottom: 1px dashed var(--line);
  font-size: 13px;
}

.acc-row span {
  width: 46px;
  color: var(--dim);
  font-size: 12px;
}

.acc-row b {
  flex: 1;
}

.acc-note {
  margin-top: 10px;
  font-size: 12.5px;
  color: var(--mut);
}

.d-row {
  display: flex;
  gap: 12px;
  font-size: 13px;
  padding: 5px 0;
}

.d-row span {
  width: 70px;
  color: var(--dim);
  flex-shrink: 0;
  font-size: 12px;
}

.evidences {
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

.timeline {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.tl-item {
  display: flex;
  gap: 10px;
  position: relative;
}

.tl-item i {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: var(--acc);
  margin-top: 7px;
  flex-shrink: 0;
}

.tl-item.off i {
  background: var(--line-2);
}

.tl-text {
  font-size: 13px;
}

.tl-item.off .tl-text {
  color: var(--dim);
}

.c-row {
  display: flex;
  justify-content: space-between;
  padding: 5px 0;
  font-size: 13px;
  color: var(--mut);
}

.c-row b {
  font-family: var(--mono);
  color: var(--txt);
}

.c-row.total {
  border-top: 1px dashed var(--line-2);
  margin-top: 6px;
  padding-top: 9px;
}

.c-row.total b {
  color: var(--acc);
}

.c-row.refund b {
  color: var(--danger);
}

.fund-state {
  margin-top: 12px;
  font-size: 12px;
  color: var(--acc);
  background: var(--acc-dim);
  border: 1px solid rgba(191, 242, 100, 0.25);
  border-radius: 8px;
  padding: 7px 10px;
}

.party {
  display: flex;
  justify-content: space-between;
  padding: 5px 0;
  font-size: 13px;
  color: var(--mut);
}

.party b {
  color: var(--txt);
  font-weight: 500;
}

.actions .full {
  width: 100%;
  margin: 0 0 8px;
}

@media (max-width: 980px) {
  .layout {
    grid-template-columns: 1fr;
  }
}
</style>
