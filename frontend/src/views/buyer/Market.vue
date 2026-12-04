<template>
  <div class="vx-page">
    <div class="vx-between head">
      <div>
        <div class="vx-sec">Account market</div>
        <h1 class="vx-title">账号市场</h1>
      </div>
      <div class="sort">
        <el-radio-group v-model="query.sort" size="small" @change="load(1)">
          <el-radio-button value="latest">最新</el-radio-button>
          <el-radio-button value="priceAsc">价格升</el-radio-button>
          <el-radio-button value="priceDesc">价格降</el-radio-button>
        </el-radio-group>
      </div>
    </div>

    <div class="filter">
      <div class="frow">
        <span class="flabel">游戏</span>
        <button
          v-for="g in games"
          :key="g"
          class="chip"
          :class="{ on: query.game === g }"
          @click="pickGame(g)"
        >
          {{ g }}
        </button>
      </div>
      <div class="frow">
        <span class="flabel">类型</span>
        <button
          v-for="t in types"
          :key="t.value"
          class="chip"
          :class="{ on: query.type === t.value }"
          @click="pickType(t.value)"
        >
          {{ t.label }}
        </button>
        <span class="flabel" style="margin-left: 18px">价格</span>
        <el-input v-model="priceMin" placeholder="最低" class="pinput" size="small" @change="load(1)" />
        <span class="dim">—</span>
        <el-input v-model="priceMax" placeholder="最高" class="pinput" size="small" @change="load(1)" />
        <el-input
          v-model="query.keyword"
          placeholder="搜索标题 / 区服"
          class="kinput"
          size="small"
          clearable
          @keyup.enter="load(1)"
          @clear="load(1)"
        >
          <template #append>
            <el-button @click="load(1)">搜索</el-button>
          </template>
        </el-input>
      </div>
    </div>

    <div v-loading="loading" class="grid">
      <ProductCard v-for="p in list" :key="p.id" :p="p" />
    </div>
    <div v-if="!loading && list.length === 0" class="vx-empty">没有符合条件的账号，换个筛选条件试试</div>

    <div class="pager">
      <el-pagination
        v-if="total > query.size"
        v-model:current-page="query.page"
        :page-size="query.size"
        :total="total"
        layout="prev, pager, next"
        background
        @current-change="load"
      />
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { publicApi } from '@/api'
import { GAME_LIST } from '@/utils/format'
import ProductCard from '@/components/ProductCard.vue'

const route = useRoute()
const games = ['全部', ...GAME_LIST]
const types = [
  { value: 'ALL', label: '全部' },
  { value: 'SALE', label: '整号出售' },
  { value: 'RENT', label: '账号出租' }
]

const query = reactive({
  keyword: route.query.keyword || '',
  game: '全部',
  type: 'ALL',
  sort: 'latest',
  page: 1,
  size: 12
})
const priceMin = ref('')
const priceMax = ref('')
const list = ref([])
const total = ref(0)
const loading = ref(false)

function pickGame(g) {
  query.game = g
  load(1)
}

function pickType(t) {
  query.type = t
  load(1)
}

async function load(page) {
  if (page) query.page = page
  loading.value = true
  try {
    const data = await publicApi.products({
      keyword: query.keyword || undefined,
      game: query.game === '全部' ? undefined : query.game,
      type: query.type === 'ALL' ? undefined : query.type,
      sort: query.sort,
      page: query.page,
      size: query.size,
      minPrice: priceMin.value ? Number(priceMin.value) : undefined,
      maxPrice: priceMax.value ? Number(priceMax.value) : undefined
    })
    list.value = data.records || []
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

onMounted(() => load(1))
</script>

<style scoped>
.head {
  margin-bottom: 18px;
}

.sort {
  align-self: flex-end;
}

.filter {
  background: var(--card);
  border: 1px solid var(--line);
  border-radius: var(--r);
  padding: 14px 16px;
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin-bottom: 18px;
}

.frow {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.flabel {
  font-size: 12px;
  color: var(--dim);
  margin-right: 4px;
  min-width: 32px;
}

.chip {
  font-size: 12.5px;
  padding: 5px 12px;
  border-radius: 8px;
  border: 1px solid var(--line-2);
  color: var(--mut);
  background: var(--card-2);
}

.chip:hover {
  color: var(--txt);
}

.chip.on {
  color: var(--acc);
  border-color: rgba(191, 242, 100, 0.45);
  background: var(--acc-dim);
}

.pinput {
  width: 88px;
}

.kinput {
  width: 260px;
  margin-left: auto;
}

.dim {
  color: var(--dim);
}

.grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 14px;
}

.pager {
  display: flex;
  justify-content: center;
  margin-top: 26px;
}

@media (max-width: 980px) {
  .grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .kinput {
    width: 100%;
    margin-left: 0;
  }
}

@media (max-width: 640px) {
  .grid {
    grid-template-columns: 1fr;
  }
}
</style>
