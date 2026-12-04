<template>
  <div>
    <div style="margin-bottom: 14px">
      <h2 class="vx-title">平台配置</h2>
    </div>

    <div class="layout">
      <div class="vx-card">
        <h3 class="sec-h">交易参数</h3>
        <el-form label-position="top">
          <div class="two">
            <el-form-item label="平台抽成费率（%）">
              <el-input-number v-model="form['fee.rate']" :min="0" :max="30" :step="0.5" style="width: 100%" />
            </el-form-item>
            <el-form-item label="租号押金比例（%）">
              <el-input-number v-model="form['deposit.rate']" :min="0" :max="200" :step="10" style="width: 100%" />
            </el-form-item>
          </div>
          <div class="two">
            <el-form-item label="整号验收时长（小时）">
              <el-input-number v-model="form['accept.hours']" :min="1" :max="720" style="width: 100%" />
            </el-form-item>
            <el-form-item label="交付超时时长（小时）">
              <el-input-number v-model="form['deliver.hours']" :min="1" :max="240" style="width: 100%" />
            </el-form-item>
          </div>
          <div class="two">
            <el-form-item label="售后窗口（天）">
              <el-input-number v-model="form['after.sale.days']" :min="0" :max="60" style="width: 100%" />
            </el-form-item>
            <el-form-item label="纠纷答辩时限（小时）">
              <el-input-number v-model="form['dispute.reply.hours']" :min="1" :max="240" style="width: 100%" />
            </el-form-item>
          </div>
          <el-form-item label="最低提现金额（元）">
            <el-input-number v-model="form['withdraw.min']" :min="1" :step="10" style="width: 100%" />
          </el-form-item>
          <el-form-item label="平台公告（首页展示）">
            <el-input v-model="form['notice']" type="textarea" :rows="3" />
          </el-form-item>
          <el-button type="primary" :loading="saving" @click="save">保存配置</el-button>
        </el-form>
      </div>

      <div class="col">
        <div class="vx-card">
          <h3 class="sec-h">公告管理</h3>
          <el-form label-position="top">
            <el-form-item label="标题">
              <el-input v-model="noticeForm.title" />
            </el-form-item>
            <el-form-item label="内容">
              <el-input v-model="noticeForm.content" type="textarea" :rows="2" />
            </el-form-item>
            <el-button @click="addNotice">发布公告</el-button>
          </el-form>

          <div v-for="n in notices" :key="n.id" class="notice">
            <div class="vx-between">
              <b>{{ n.title }}</b>
              <el-button size="small" link type="danger" @click="removeNotice(n.id)">删除</el-button>
            </div>
            <div class="vx-tiny vx-dim">{{ n.content }}</div>
            <div class="vx-tiny vx-dim">{{ dt(n.createdAt) }}</div>
          </div>
        </div>

        <div class="vx-card">
          <div class="vx-between" style="margin-bottom: 8px">
            <h3 class="sec-h" style="margin: 0">管理员操作日志</h3>
            <el-button size="small" @click="loadLogs">刷新</el-button>
          </div>
          <div v-for="l in logs" :key="l.id" class="log">
            <div class="vx-mono vx-tiny">{{ l.action }}</div>
            <div class="vx-tiny vx-dim">{{ l.detail }} · {{ dt(l.createdAt) }}</div>
          </div>
          <div v-if="logs.length === 0" class="vx-tiny vx-dim">暂无日志</div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { adminApi } from '@/api'
import { dt } from '@/utils/format'

const form = reactive({})
const saving = ref(false)
const notices = ref([])
const logs = ref([])
const noticeForm = reactive({ title: '', content: '' })

async function load() {
  const cfg = await adminApi.config()
  Object.assign(form, {
    'fee.rate': Number(cfg['fee.rate'] || 5),
    'deposit.rate': Number(cfg['deposit.rate'] || 50),
    'accept.hours': Number(cfg['accept.hours'] || 72),
    'deliver.hours': Number(cfg['deliver.hours'] || 24),
    'after.sale.days': Number(cfg['after.sale.days'] || 7),
    'dispute.reply.hours': Number(cfg['dispute.reply.hours'] || 48),
    'withdraw.min': Number(cfg['withdraw.min'] || 10),
    notice: cfg['notice'] || ''
  })
}

async function loadNotices() {
  notices.value = await adminApi.notices()
}

async function loadLogs() {
  logs.value = await adminApi.logs()
}

async function save() {
  saving.value = true
  try {
    const values = {}
    Object.entries(form).forEach(([k, v]) => {
      values[k] = String(v)
    })
    await adminApi.updateConfig(values)
    ElMessage.success('配置已保存并立即生效')
    loadLogs()
  } finally {
    saving.value = false
  }
}

async function addNotice() {
  if (!noticeForm.title || !noticeForm.content) {
    ElMessage.warning('请填写公告标题和内容')
    return
  }
  await adminApi.addNotice({ ...noticeForm })
  ElMessage.success('公告已发布')
  noticeForm.title = ''
  noticeForm.content = ''
  loadNotices()
  loadLogs()
}

async function removeNotice(id) {
  await adminApi.removeNotice(id)
  ElMessage.success('已删除')
  loadNotices()
}

onMounted(async () => {
  await load()
  await loadNotices()
  await loadLogs()
})
</script>

<style scoped>
.layout {
  display: grid;
  grid-template-columns: 1.15fr 0.85fr;
  gap: 16px;
  align-items: start;
}

.col {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.sec-h {
  margin: 0 0 12px;
  font-size: 14px;
}

.two {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 14px;
}

.notice {
  border-top: 1px solid var(--line);
  padding: 10px 0;
}

.log {
  border-top: 1px dashed var(--line);
  padding: 7px 0;
}

@media (max-width: 980px) {
  .layout {
    grid-template-columns: 1fr;
  }
  .two {
    grid-template-columns: 1fr;
  }
}
</style>
