<template>
  <div class="login-page">
    <div class="brand">
      <div class="logo">
        <span class="logo-mk">V</span>
        <span class="logo-tx">VXCHANGE</span>
      </div>
      <h1>游戏账号<br />担保交易平台</h1>
      <p class="sub">
        整号出售与账号出租，全程资金托管。买家确认收货后才结算给卖家，纠纷由平台仲裁。
      </p>
      <div class="points">
        <div class="pt"><b>01</b><span>资金托管，卖家不能提前拿到钱</span></div>
        <div class="pt"><b>02</b><span>72 小时验收，7 天售后申诉</span></div>
        <div class="pt"><b>03</b><span>纠纷双向答辩，平台裁决退款</span></div>
      </div>
    </div>

    <div class="panel-wrap">
      <div class="panel">
        <div class="tabs">
          <button :class="{ on: mode === 'login' }" @click="mode = 'login'">登录</button>
          <button :class="{ on: mode === 'register' }" @click="mode = 'register'">注册</button>
        </div>

        <el-form v-if="mode === 'login'" :model="loginForm" label-position="top" @submit.prevent>
          <el-form-item label="账号">
            <el-input v-model="loginForm.username" size="large" placeholder="请输入账号" />
          </el-form-item>
          <el-form-item label="密码">
            <el-input
              v-model="loginForm.password"
              size="large"
              type="password"
              show-password
              placeholder="请输入密码"
              @keyup.enter="doLogin"
            />
          </el-form-item>
          <el-button type="primary" size="large" class="submit" :loading="loading" @click="doLogin">
            登录
          </el-button>
        </el-form>

        <el-form v-else :model="regForm" label-position="top" @submit.prevent>
          <el-form-item label="账号（4-20 位字母/数字）">
            <el-input v-model="regForm.username" size="large" placeholder="例如 player001" />
          </el-form-item>
          <el-form-item label="昵称">
            <el-input v-model="regForm.nickname" size="large" placeholder="展示给其他玩家" />
          </el-form-item>
          <el-form-item label="密码（至少 6 位）">
            <el-input v-model="regForm.password" size="large" type="password" show-password />
          </el-form-item>
          <el-form-item label="手机号（选填）">
            <el-input v-model="regForm.phone" size="large" />
          </el-form-item>
          <el-button type="primary" size="large" class="submit" :loading="loading" @click="doRegister">
            注册并登录
          </el-button>
        </el-form>

        <div class="demo">
          <div class="demo-title">演示账号（密码均为 123456）</div>
          <div class="demo-list">
            <button @click="quick('buyer01')">买家 · 半山雾</button>
            <button @click="quick('seller01')">卖家 · 夜航船</button>
            <button @click="quick('seller02')">卖家 · 落日邮差</button>
            <button @click="quick('admin')">管理员 · 运营</button>
          </div>
        </div>

        <router-link to="/" class="back">← 先随便逛逛市场</router-link>
      </div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/store/user'

const store = useUserStore()
const router = useRouter()
const route = useRoute()
const mode = ref('login')
const loading = ref(false)

const loginForm = reactive({ username: '', password: '' })
const regForm = reactive({ username: '', nickname: '', password: '', phone: '' })

function redirectAfterLogin(user) {
  const target = route.query.redirect
  if (target) {
    router.push(target)
    return
  }
  router.push(user.role === 'ADMIN' ? '/admin' : '/')
}

async function doLogin() {
  if (!loginForm.username || !loginForm.password) {
    ElMessage.warning('请填写账号和密码')
    return
  }
  loading.value = true
  try {
    const data = await store.login({ ...loginForm })
    ElMessage.success('欢迎回来，' + data.user.nickname)
    redirectAfterLogin(data.user)
  } catch (e) {
    /* 拦截器已提示 */
  } finally {
    loading.value = false
  }
}

async function doRegister() {
  if (!regForm.username || !regForm.nickname || !regForm.password) {
    ElMessage.warning('请把必填项填完')
    return
  }
  loading.value = true
  try {
    const data = await store.register({ ...regForm })
    ElMessage.success('注册成功，已自动登录')
    redirectAfterLogin(data.user)
  } catch (e) {
    /* 拦截器已提示 */
  } finally {
    loading.value = false
  }
}

async function quick(username) {
  loginForm.username = username
  loginForm.password = '123456'
  await doLogin()
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: grid;
  grid-template-columns: 1.1fr 0.9fr;
  position: relative;
  z-index: 1;
}

.brand {
  padding: 70px 60px;
  display: flex;
  flex-direction: column;
  justify-content: center;
  border-right: 1px solid var(--line);
}

.logo {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 44px;
}

.logo-mk {
  width: 34px;
  height: 34px;
  border-radius: 10px;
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
  letter-spacing: 0.14em;
  font-size: 17px;
}

h1 {
  font-size: 42px;
  line-height: 1.25;
  margin: 0 0 18px;
  letter-spacing: -0.5px;
}

.sub {
  color: var(--mut);
  max-width: 420px;
  font-size: 14.5px;
  line-height: 1.8;
}

.points {
  margin-top: 38px;
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.pt {
  display: flex;
  gap: 14px;
  align-items: baseline;
  color: var(--mut);
  font-size: 13.5px;
}

.pt b {
  font-family: var(--mono);
  color: var(--acc);
  font-size: 12px;
}

.panel-wrap {
  display: grid;
  place-items: center;
  padding: 40px 24px;
}

.panel {
  width: 100%;
  max-width: 400px;
  background: var(--card);
  border: 1px solid var(--line);
  border-radius: 18px;
  padding: 26px 28px 22px;
}

.tabs {
  display: flex;
  gap: 6px;
  margin-bottom: 20px;
}

.tabs button {
  flex: 1;
  padding: 9px;
  border-radius: 9px;
  background: var(--card-2);
  border: 1px solid var(--line);
  color: var(--mut);
  font-size: 13.5px;
}

.tabs button.on {
  color: var(--acc);
  border-color: rgba(191, 242, 100, 0.4);
  background: var(--acc-dim);
}

.submit {
  width: 100%;
  margin-top: 4px;
}

.demo {
  margin-top: 22px;
  padding-top: 18px;
  border-top: 1px dashed var(--line-2);
}

.demo-title {
  font-size: 12px;
  color: var(--dim);
  margin-bottom: 9px;
}

.demo-list {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px;
}

.demo-list button {
  font-size: 12px;
  padding: 7px 8px;
  border-radius: 8px;
  border: 1px solid var(--line-2);
  color: var(--mut);
  background: var(--card-2);
}

.demo-list button:hover {
  color: var(--acc);
  border-color: rgba(191, 242, 100, 0.4);
}

.back {
  display: block;
  text-align: center;
  margin-top: 18px;
  font-size: 12.5px;
  color: var(--dim);
}

.back:hover {
  color: var(--txt);
}

:deep(.el-form-item__label) {
  color: var(--mut);
  font-size: 12.5px;
  padding-bottom: 4px;
}

@media (max-width: 900px) {
  .login-page {
    grid-template-columns: 1fr;
  }
  .brand {
    display: none;
  }
}
</style>
