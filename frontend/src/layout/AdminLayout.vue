<template>
  <div class="admin">
    <aside class="side">
      <router-link class="logo" to="/admin">
        <span class="logo-mk">V</span>
        <span class="logo-tx">VXCHANGE<small>Console</small></span>
      </router-link>

      <div class="side-sec">运营</div>
      <nav class="snav">
        <router-link to="/admin" exact-active-class="on">
          <span class="ic">▤</span>数据看板
        </router-link>
        <router-link to="/admin/audit" active-class="on">
          <span class="ic">◈</span>商品审核
          <span v-if="counts.audit > 0" class="cnt">{{ counts.audit }}</span>
        </router-link>
        <router-link to="/admin/disputes" active-class="on">
          <span class="ic">⚖</span>纠纷工单
          <span v-if="counts.dispute > 0" class="cnt">{{ counts.dispute }}</span>
        </router-link>
        <router-link to="/admin/withdraw" active-class="on">
          <span class="ic">◉</span>提现审核
          <span v-if="counts.withdraw > 0" class="cnt">{{ counts.withdraw }}</span>
        </router-link>
      </nav>

      <div class="side-sec">系统</div>
      <nav class="snav">
        <router-link to="/admin/users" active-class="on">
          <span class="ic">◍</span>用户管理
        </router-link>
        <router-link to="/admin/config" active-class="on">
          <span class="ic">⚙</span>平台配置
        </router-link>
      </nav>

      <div class="side-ft">
        <router-link to="/" class="back"><span class="ic">←</span> 返回买家端</router-link>
        <div class="dim tiny">演示环境 · 本地数据</div>
      </div>
    </aside>

    <div class="admin-main">
      <header class="admin-hd">
        <div class="row">
          <span class="eyebrow">Platform console</span>
          <span class="sep"></span>
          <span class="crumb">{{ currentTitle }}</span>
        </div>
        <div class="spacer"></div>
        <el-button size="small" @click="reload">刷新数据</el-button>
        <el-dropdown trigger="click" @command="onCommand">
          <div class="row" style="cursor: pointer">
            <div class="avatar">管</div>
            <span class="tiny mut">{{ store.user?.nickname || '管理员' }}</span>
          </div>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="buyer">回到买家端</el-dropdown-item>
              <el-dropdown-item divided command="logout">退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </header>

      <div class="admin-bd">
        <router-view :key="reloadKey" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import { adminApi } from '@/api'

const store = useUserStore()
const route = useRoute()
const router = useRouter()
const counts = ref({ audit: 0, dispute: 0, withdraw: 0 })
const reloadKey = ref(0)

const titles = {
  adminDash: '数据看板',
  adminAudit: '商品审核',
  adminDisputes: '纠纷工单',
  adminWithdraw: '提现审核',
  adminUsers: '用户管理',
  adminConfig: '平台配置'
}
const currentTitle = computed(() => titles[route.name] || '运营后台')

async function loadCounts() {
  try {
    const [stats, reply, judging] = await Promise.all([
      adminApi.stats(),
      adminApi.disputes('SELLER_REPLY'),
      adminApi.disputes('JUDGING')
    ])
    counts.value = {
      audit: stats.pendingProducts || 0,
      dispute: (reply?.length || 0) + (judging?.length || 0),
      withdraw: 0
    }
    const wd = await adminApi.withdrawals('PENDING')
    counts.value.withdraw = wd?.length || 0
  } catch (e) {
    /* 忽略计数失败 */
  }
}

function reload() {
  reloadKey.value++
  loadCounts()
}

function onCommand(cmd) {
  if (cmd === 'logout') {
    store.logout()
    router.push('/login')
    return
  }
  router.push('/')
}

onMounted(() => {
  store.refreshMe().catch(() => {})
  loadCounts()
})
</script>

<style scoped>
.admin {
  display: flex;
  min-height: 100vh;
  position: relative;
  z-index: 1;
}

.side {
  width: 216px;
  flex-shrink: 0;
  background: var(--bg-2);
  border-right: 1px solid var(--line);
  padding: 16px 12px;
  display: flex;
  flex-direction: column;
  position: sticky;
  top: 0;
  height: 100vh;
  overflow-y: auto;
}

.logo {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 4px 6px 18px;
}

.logo-mk {
  width: 30px;
  height: 30px;
  border-radius: 9px;
  background: linear-gradient(135deg, #d6ff8a, #9ad63c);
  color: #0a0d08;
  font-family: var(--mono);
  font-weight: 700;
  display: grid;
  place-items: center;
}

.logo-tx {
  font-family: var(--mono);
  font-weight: 700;
  font-size: 14px;
  letter-spacing: 0.06em;
  display: flex;
  flex-direction: column;
  line-height: 1.1;
}

.logo-tx small {
  font-family: var(--sans);
  font-size: 10px;
  color: var(--dim);
  letter-spacing: 0.22em;
  font-weight: 400;
}

.side-sec {
  font-family: var(--mono);
  font-size: 10px;
  letter-spacing: 0.2em;
  color: var(--dim);
  padding: 14px 10px 7px;
  text-transform: uppercase;
}

.snav {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.snav a {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 9px 11px;
  border-radius: 9px;
  font-size: 13.5px;
  color: var(--mut);
}

.snav a:hover {
  background: var(--card-2);
  color: var(--txt);
}

.snav a.on {
  background: var(--acc-dim);
  color: var(--acc);
}

.ic {
  font-size: 13px;
  width: 15px;
  text-align: center;
  opacity: 0.9;
}

.cnt {
  margin-left: auto;
  background: var(--danger);
  color: #fff;
  font-size: 10px;
  border-radius: 7px;
  padding: 0 5px;
  font-family: var(--mono);
}

.side-ft {
  margin-top: auto;
  padding-top: 16px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.back {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12.5px;
  color: var(--mut);
  padding: 8px 10px;
  border-top: 1px solid var(--line);
}

.admin-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.admin-hd {
  height: 58px;
  border-bottom: 1px solid var(--line);
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 0 24px;
  background: rgba(8, 10, 15, 0.7);
  backdrop-filter: blur(10px);
  position: sticky;
  top: 0;
  z-index: 10;
}

.row {
  display: flex;
  align-items: center;
  gap: 10px;
}

.eyebrow {
  font-family: var(--mono);
  font-size: 11px;
  letter-spacing: 0.2em;
  color: var(--acc);
  text-transform: uppercase;
}

.sep {
  width: 1px;
  height: 12px;
  background: var(--line-2);
}

.crumb {
  font-size: 13px;
  color: var(--mut);
}

.spacer {
  flex: 1;
}

.avatar {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  background: var(--card-3);
  border: 1px solid var(--line-2);
  display: grid;
  place-items: center;
  font-size: 11px;
  color: var(--acc);
}

.mut {
  color: var(--mut);
}

.tiny {
  font-size: 12px;
}

.dim {
  color: var(--dim);
  font-size: 11px;
  padding-left: 10px;
}

.admin-bd {
  padding: 22px 24px 48px;
  flex: 1;
}

@media (max-width: 860px) {
  .side {
    width: 64px;
    padding: 12px 8px;
  }
  .logo-tx,
  .side-sec,
  .snav a:not(.on) span:not(.ic),
  .back,
  .dim {
    display: none;
  }
}
</style>
