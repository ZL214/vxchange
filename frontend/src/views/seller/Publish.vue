<template>
  <div class="vx-page">
    <div class="vx-between" style="margin-bottom: 16px">
      <div>
        <div class="vx-sec">{{ isEdit ? 'Edit account' : 'Publish account' }}</div>
        <h1 class="vx-title">{{ isEdit ? '编辑商品' : '发布账号' }}</h1>
      </div>
      <el-button @click="$router.push('/seller/products')">返回列表</el-button>
    </div>

    <div v-loading="loading" class="layout">
      <div class="vx-card">
        <h3 class="sec-h">基础信息</h3>
        <el-form label-position="top">
          <el-form-item label="商品标题">
            <el-input v-model="form.title" maxlength="60" show-word-limit placeholder="例如：王者荣耀 荣耀王者 64星 全英雄 208皮肤 可换绑" />
          </el-form-item>
          <div class="two">
            <el-form-item label="游戏">
              <el-select v-model="form.game" placeholder="选择游戏" style="width: 100%">
                <el-option v-for="g in GAME_LIST" :key="g" :label="g" :value="g" />
              </el-select>
            </el-form-item>
            <el-form-item label="区服">
              <el-input v-model="form.server" placeholder="例如：微信区 · 安卓" />
            </el-form-item>
          </div>

          <el-form-item label="交易方式">
            <el-radio-group v-model="form.type">
              <el-radio-button value="SALE">仅出售</el-radio-button>
              <el-radio-button value="RENT">仅出租</el-radio-button>
              <el-radio-button value="BOTH">出售 + 出租</el-radio-button>
            </el-radio-group>
          </el-form-item>

          <div class="two">
            <el-form-item v-if="form.type !== 'RENT'" label="出售价格（元）">
              <el-input-number v-model="form.price" :min="1" :step="10" style="width: 100%" />
            </el-form-item>
            <el-form-item v-if="form.type !== 'SALE'" label="日租金（元/天）">
              <el-input-number v-model="form.rentDay" :min="1" :step="1" style="width: 100%" />
            </el-form-item>
          </div>

          <div class="two">
            <el-form-item label="等级">
              <el-input v-model="form.level" placeholder="例如 Lv.80 / AR60" />
            </el-form-item>
            <el-form-item label="段位">
              <el-input v-model="form.rankName" placeholder="例如 荣耀王者 · 64星" />
            </el-form-item>
          </div>
          <div class="two">
            <el-form-item label="英雄/角色数">
              <el-input-number v-model="form.heroes" :min="0" style="width: 100%" />
            </el-form-item>
            <el-form-item label="皮肤数">
              <el-input-number v-model="form.skins" :min="0" style="width: 100%" />
            </el-form-item>
          </div>
          <div class="two">
            <el-form-item label="绑定情况">
              <el-input v-model="form.bindInfo" placeholder="例如 手机可换绑 · 未实名" />
            </el-form-item>
            <el-form-item label="封禁记录">
              <el-input v-model="form.banInfo" placeholder="例如 无封禁记录" />
            </el-form-item>
          </div>
          <el-form-item label="账号描述">
            <el-input v-model="form.description" type="textarea" :rows="5" placeholder="描述账号亮点、是否可改绑、交易后如何配合" />
          </el-form-item>
        </el-form>
      </div>

      <div class="right">
        <div class="vx-card">
          <h3 class="sec-h">截图（选填，最多 6 张）</h3>
          <el-upload
            list-type="picture-card"
            :http-request="upload"
            :on-remove="onRemove"
            :file-list="fileList"
            :limit="6"
          >
            <span style="font-size: 20px; color: var(--dim)">＋</span>
          </el-upload>
        </div>

        <div class="vx-card">
          <h3 class="sec-h">费用</h3>
          <div class="row"><span>押金比例</span><b>{{ Math.round(depositRate * 100) }}%</b></div>
          <div class="row"><span>平台服务费</span><b>{{ feeRate }}%</b></div>
        </div>

        <el-button type="primary" size="large" class="submit" :loading="saving" @click="submit">
          {{ isEdit ? '保存并重新提交审核' : '提交审核' }}
        </el-button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { productApi, publicApi, uploadApi } from '@/api'
import { GAME_LIST } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const isEdit = ref(!!route.params.id)
const loading = ref(false)
const saving = ref(false)
const depositRate = ref(0.5)
const feeRate = ref(5)
const fileList = ref([])

const form = reactive({
  title: '',
  game: '',
  server: '',
  type: 'SALE',
  price: 100,
  rentDay: 10,
  level: '',
  rankName: '',
  heroes: 0,
  skins: 0,
  bindInfo: '手机可换绑 · 未实名',
  banInfo: '无封禁记录',
  description: ''
})
const images = ref([])

async function upload(options) {
  try {
    const data = await uploadApi.image(options.file)
    images.value.push(data.url)
    fileList.value.push({ name: data.url, url: data.url })
    ElMessage.success('上传成功')
  } catch (e) {
    /* 已提示 */
  }
}

function onRemove(file) {
  const url = file.url || file.response?.url
  images.value = images.value.filter((u) => u !== url)
}

async function submit() {
  if (!form.title || !form.game || !form.server || !form.description) {
    ElMessage.warning('请把标题、游戏、区服、描述填写完整')
    return
  }
  saving.value = true
  try {
    const payload = { ...form, images: images.value }
    if (isEdit.value) {
      await productApi.update(route.params.id, payload)
      ElMessage.success('已保存，关键信息变更需重新审核')
    } else {
      await productApi.create(payload)
      ElMessage.success('已提交审核，通过后自动上架')
    }
    router.push('/seller/products')
  } catch (e) {
    /* 已提示 */
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  loading.value = true
  try {
    const cfg = await publicApi.config()
    depositRate.value = Number(cfg['deposit.rate'] || 50) / 100
    feeRate.value = Number(cfg['fee.rate'] || 5)
    if (isEdit.value) {
      const data = await productApi.manageDetail(route.params.id)
      const p = data.product
      Object.assign(form, {
        title: p.title,
        game: p.game,
        server: p.server,
        type: p.type,
        price: p.price || 100,
        rentDay: p.rentDay || 10,
        level: p.level,
        rankName: p.rankName,
        heroes: p.heroes || 0,
        skins: p.skins || 0,
        bindInfo: p.bindInfo,
        banInfo: p.banInfo,
        description: p.description
      })
      images.value = p.images || []
      fileList.value = images.value.map((u) => ({ name: u, url: u }))
    }
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.layout {
  display: grid;
  grid-template-columns: 1.5fr 0.8fr;
  gap: 16px;
  align-items: start;
}

.right {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.sec-h {
  margin: 0 0 14px;
  font-size: 14px;
}

.two {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 14px;
}

.row {
  display: flex;
  justify-content: space-between;
  padding: 6px 0;
  font-size: 13px;
  color: var(--mut);
}

.row b {
  color: var(--acc);
  font-family: var(--mono);
}

.submit {
  width: 100%;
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
