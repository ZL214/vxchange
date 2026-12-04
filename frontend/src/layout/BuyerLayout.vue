<template>
  <div class="shell">
    <header class="topbar">
      <div class="container topbar-in">
        <router-link class="logo" to="/">
          <span class="logo-mk">V</span>
          <span class="logo-tx">VXCHANGE<small>担保交易</small></span>
        </router-link>

        <nav class="nav">
          <router-link to="/" exact-active-class="on">首页</router-link>
          <router-link to="/market" active-class="on">账号市场</router-link>
          <router-link to="/orders" active-class="on">我的订单</router-link>
          <router-link to="/refunds" active-class="on">退款记录</router-link>
        </nav>

        <div class="right">
          <router-link to="/seller" class="portal-btn">卖家中心</router-link>
          <router-link v-if="store.isAdmin" to="/admin" class="portal-btn">运营后台</router-link>

          <router-link v-if="store.isLogin" to="/notifications" class="bell">
            <el-icon><Bell /></el-icon>
            <i v-if="store.unread > 0" class="dot">{{ store.unread > 99 ? '99+' : store.unread }}</i>
          </router-link>

          <el-dropdown v-if="store.isLogin" trigger="click" @command="onCommand">
            <div class="avatar">{{ avatarText }}</div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile">个人资料</el-dropdown-item>
                <el-dropdown-item command="orders">我的订单</el-dropdown-item>
                <el-dropdown-item command="seller">卖家中心</el-dropdown-item>
                <el-dropdown-item v-if="store.isAdmin" command="admin">运营后台</el-dropdown-item>
                <el-dropdown-item divided command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>

          <router-link v-else to="/login" class="login-btn">登录 / 注册</router-link>
        </div>
      </div>
    </header>

    <main class="main">
      <router-view />
    </main>

    <footer class="foot">
      <div class="container foot-in">
        <span class="dim tiny">VXCHANGE · 游戏账号担保交易平台 · 毕业设计演示，资金为模拟托管</span>
        <span class="row-tiny">
          <span>资金托管</span><span>72h 验收</span><span>7 天售后</span>
        </span>
      </div>
    </footer>
  </div>
</template>

<script setup>
import { computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'

const store = useUserStore()
const router = useRouter()
const route = useRoute()

const avatarText = computed(() => (store.user?.nickname || 'U').slice(0, 1))

function onCommand(cmd) {
  if (cmd === 'logout') {
    store.logout()
    router.push('/')
    return
  }
  router.push('/' + cmd)
}

onMounted(() => {
  if (store.isLogin) {
    store.refreshMe().catch(() => {})
    store.loadUnread()
  }
})

watch(() => route.fullPath, () => {
  if (store.isLogin) store.loadUnread()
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
  background: rgba(8, 10, 15, 0.82);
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
  gap: 26px;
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
  letter-spacing: 0.24em;
  font-weight: 400;
}

.nav {
  display: flex;
  gap: 4px;
  flex: 1;
}

.nav a {
  padding: 7px 13px;
  border-radius: 8px;
  font-size: 13.5px;
  color: var(--mut);
  transition: 0.15s;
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
  color: var(--txt);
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
  padding: 0 3px;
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

.login-btn {
  font-size: 13px;
  padding: 7px 15px;
  border-radius: 9px;
  background: var(--acc);
  color: #0a0d08;
  font-weight: 600;
}

.main {
  flex: 1;
  position: relative;
  z-index: 1;
}

.foot {
  border-top: 1px solid var(--line);
  padding: 18px 0 26px;
  position: relative;
  z-index: 1;
}

.foot-in {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
}

.row-tiny {
  display: flex;
  gap: 14px;
  color: var(--dim);
  font-size: 12px;
}

.tiny {
  font-size: 12px;
}

.dim {
  color: var(--dim);
}

@media (max-width: 900px) {
  .nav {
    display: none;
  }
  .portal-btn {
    display: none;
  }
}
</style>
