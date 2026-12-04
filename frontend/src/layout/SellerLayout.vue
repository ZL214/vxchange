<template>
  <div class="shell">
    <header class="topbar">
      <div class="container topbar-in">
        <router-link class="logo" to="/seller">
          <span class="logo-mk">V</span>
          <span class="logo-tx">VXCHANGE<small>卖家中心</small></span>
        </router-link>

        <nav class="nav">
          <router-link to="/seller" exact-active-class="on">概览</router-link>
          <router-link to="/seller/products" active-class="on">我的商品</router-link>
          <router-link to="/seller/publish" active-class="on">发布账号</router-link>
          <router-link to="/seller/orders" active-class="on">订单</router-link>
          <router-link to="/seller/wallet" active-class="on">钱包</router-link>
          <router-link to="/seller/disputes" active-class="on">
            纠纷答辩
            <i v-if="pendingDisputes > 0" class="badge">{{ pendingDisputes }}</i>
          </router-link>
        </nav>

        <div class="right">
          <router-link to="/" class="portal-btn">返回买家端</router-link>
          <router-link to="/notifications" class="bell">
            <el-icon><Bell /></el-icon>
            <i v-if="store.unread > 0" class="dot">{{ store.unread > 99 ? '99+' : store.unread }}</i>
          </router-link>
          <el-dropdown trigger="click" @command="onCommand">
            <div class="avatar">{{ (store.user?.nickname || 'S').slice(0, 1) }}</div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile">个人资料</el-dropdown-item>
                <el-dropdown-item v-if="store.isAdmin" command="admin">运营后台</el-dropdown-item>
                <el-dropdown-item divided command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </div>
    </header>

    <main class="main">
      <router-view />
    </main>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import { disputeApi } from '@/api'

const store = useUserStore()
const router = useRouter()
const pendingDisputes = ref(0)

function onCommand(cmd) {
  if (cmd === 'logout') {
    store.logout()
    router.push('/login')
    return
  }
  router.push('/' + cmd)
}

onMounted(async () => {
  store.loadUnread()
  store.refreshMe().catch(() => {})
  try {
    const list = await disputeApi.seller()
    pendingDisputes.value = list.filter((d) => d.state === 'SELLER_REPLY').length
  } catch (e) {
    pendingDisputes.value = 0
  }
})
</script>

<style scoped>
.shell {
  min-height: 100%;
  display: flex;
  flex-direction: column;
}

.topbar {
  position: sticky;
  top: 0;
  z-index: 20;
  backdrop-filter: blur(14px);
  background: rgba(8, 10, 15, 0.85);
  border-bottom: 1px solid var(--line);
}

.container {
  max-width: 1240px;
  margin: 0 auto;
  padding: 0 22px;
}

.topbar-in {
  height: 62px;
  display: flex;
  align-items: center;
  gap: 24px;
}

.logo {
  display: flex;
  align-items: center;
  gap: 9px;
  flex-shrink: 0;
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
  letter-spacing: 0.08em;
  font-size: 15px;
  display: flex;
  flex-direction: column;
  line-height: 1.1;
}

.logo-tx small {
  font-family: var(--sans);
  font-size: 10px;
  color: var(--dim);
  letter-spacing: 0.2em;
  font-weight: 400;
}

.nav {
  display: flex;
  gap: 2px;
  flex: 1;
}

.nav a {
  padding: 7px 12px;
  border-radius: 8px;
  font-size: 13.5px;
  color: var(--mut);
  position: relative;
  white-space: nowrap;
}

.nav a:hover {
  color: var(--txt);
  background: var(--card-2);
}

.nav a.on {
  color: var(--acc);
  background: var(--acc-dim);
}

.badge {
  background: var(--danger);
  color: #fff;
  font-size: 9px;
  font-style: normal;
  border-radius: 6px;
  padding: 0 4px;
  margin-left: 3px;
}

.right {
  display: flex;
  align-items: center;
  gap: 10px;
}

.portal-btn {
  font-size: 12.5px;
  color: var(--mut);
  padding: 6px 11px;
  border: 1px solid var(--line-2);
  border-radius: 8px;
  white-space: nowrap;
}

.portal-btn:hover {
  color: var(--acc);
  border-color: rgba(191, 242, 100, 0.4);
}

.bell {
  position: relative;
  color: var(--mut);
  display: grid;
  place-items: center;
  width: 32px;
  height: 32px;
  border-radius: 8px;
}

.bell:hover {
  background: var(--card-2);
}

.dot {
  position: absolute;
  top: 1px;
  right: 0;
  background: var(--danger);
  color: #fff;
  font-size: 9px;
  font-style: normal;
  min-width: 14px;
  height: 14px;
  border-radius: 7px;
  display: grid;
  place-items: center;
}

.avatar {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  background: linear-gradient(135deg, #2e3648, #1a2030);
  border: 1px solid var(--line-2);
  display: grid;
  place-items: center;
  font-size: 12px;
  color: var(--acc);
  cursor: pointer;
}

.main {
  flex: 1;
}

@media (max-width: 980px) {
  .nav {
    overflow-x: auto;
  }
  .portal-btn {
    display: none;
  }
}
</style>
