<template>
  <div class="vx-page">
    <div class="vx-between" style="margin-bottom: 16px">
      <div>
        <div class="vx-sec">Notifications</div>
        <h1 class="vx-title">站内消息</h1>
      </div>
      <el-button size="small" @click="readAll">全部标记已读</el-button>
    </div>

    <div v-loading="loading" class="list">
      <div
        v-for="n in list"
        :key="n.id"
        class="item"
        :class="{ unread: n.readFlag === 0 }"
        @click="open(n)"
      >
        <div class="dot"></div>
        <div class="main">
          <div class="title">{{ n.title }}</div>
          <div class="content">{{ n.content }}</div>
          <div class="vx-tiny vx-dim">{{ dt(n.createdAt) }}</div>
        </div>
      </div>
      <div v-if="!loading && list.length === 0" class="vx-empty">暂无消息</div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { notifyApi } from '@/api'
import { useUserStore } from '@/store/user'
import { dt } from '@/utils/format'

const router = useRouter()
const store = useUserStore()
const list = ref([])
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    list.value = await notifyApi.list()
  } finally {
    loading.value = false
  }
}

async function open(n) {
  if (n.readFlag === 0) {
    await notifyApi.read(n.id)
    n.readFlag = 1
    store.loadUnread()
  }
  if (n.link) {
    const isSellerLink = n.link.startsWith('/seller')
    router.push(isSellerLink && store.user?.role !== 'ADMIN' ? n.link : n.link)
  }
}

async function readAll() {
  await notifyApi.readAll()
  list.value.forEach((n) => (n.readFlag = 1))
  store.loadUnread()
}

onMounted(load)
</script>

<style scoped>
.list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.item {
  display: flex;
  gap: 12px;
  background: var(--card);
  border: 1px solid var(--line);
  border-radius: var(--r);
  padding: 14px 16px;
  cursor: pointer;
}

.item:hover {
  background: var(--card-2);
}

.item.unread {
  border-color: rgba(191, 242, 100, 0.28);
}

.dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: var(--line-2);
  margin-top: 8px;
  flex-shrink: 0;
}

.item.unread .dot {
  background: var(--acc);
}

.title {
  font-size: 13.5px;
  font-weight: 600;
}

.content {
  font-size: 12.5px;
  color: var(--mut);
  margin: 3px 0 4px;
  line-height: 1.7;
}
</style>
