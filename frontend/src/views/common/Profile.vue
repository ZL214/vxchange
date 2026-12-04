<template>
  <div class="vx-page">
    <div class="vx-sec">Profile</div>
    <h1 class="vx-title">个人资料</h1>

    <div class="layout">
      <div class="vx-card">
        <h3 class="sec-h">基本信息</h3>
        <el-form label-position="top">
          <el-form-item label="账号">
            <el-input :model-value="store.user?.username" disabled />
          </el-form-item>
          <el-form-item label="昵称">
            <el-input v-model="form.nickname" />
          </el-form-item>
          <el-form-item label="手机号">
            <el-input v-model="form.phone" />
          </el-form-item>
          <el-form-item label="邮箱">
            <el-input v-model="form.email" />
          </el-form-item>
          <el-form-item label="个人简介">
            <el-input v-model="form.bio" type="textarea" :rows="3" />
          </el-form-item>
          <el-button type="primary" :loading="saving" @click="save">保存资料</el-button>
        </el-form>
      </div>

      <div class="vx-card">
        <h3 class="sec-h">我的数据</h3>
        <div class="stat-row"><span>成交笔数</span><b>{{ store.user?.dealCount || 0 }}</b></div>
        <div class="stat-row"><span>卖家评分</span><b>{{ store.user?.rating || 5 }} 分</b></div>
        <div class="stat-row"><span>账号状态</span><b>{{ statusText }}</b></div>
        <div class="stat-row"><span>注册时间</span><b>{{ dt(store.user?.createdAt) }}</b></div>

        <h3 class="sec-h" style="margin-top: 22px">修改密码</h3>
        <el-form label-position="top">
          <el-form-item label="原密码">
            <el-input v-model="pwd.oldPassword" type="password" show-password />
          </el-form-item>
          <el-form-item label="新密码">
            <el-input v-model="pwd.newPassword" type="password" show-password />
          </el-form-item>
          <el-button :loading="saving" @click="changePwd">修改密码</el-button>
        </el-form>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { authApi } from '@/api'
import { useUserStore } from '@/store/user'
import { dt } from '@/utils/format'

const store = useUserStore()
const saving = ref(false)
const form = reactive({ nickname: '', phone: '', email: '', bio: '' })
const pwd = reactive({ oldPassword: '', newPassword: '' })

const statusText = computed(() => {
  const s = store.user?.status
  return { NORMAL: '正常', WARNING: '已警告', BANNED: '已封禁' }[s] || s
})

async function save() {
  saving.value = true
  try {
    await authApi.updateProfile({ ...form })
    await store.refreshMe()
    ElMessage.success('资料已更新')
  } finally {
    saving.value = false
  }
}

async function changePwd() {
  if (!pwd.oldPassword || !pwd.newPassword) {
    ElMessage.warning('请填写原密码和新密码')
    return
  }
  saving.value = true
  try {
    await authApi.changePassword({ ...pwd })
    ElMessage.success('密码已修改')
    pwd.oldPassword = ''
    pwd.newPassword = ''
  } finally {
    saving.value = false
  }
}

onMounted(() => {
  const u = store.user || {}
  form.nickname = u.nickname || ''
  form.phone = u.phone || ''
  form.email = u.email || ''
  form.bio = u.bio || ''
  store.refreshMe().then((u2) => {
    form.nickname = u2?.nickname || ''
  })
})
</script>

<style scoped>
.layout {
  display: grid;
  grid-template-columns: 1.2fr 0.8fr;
  gap: 16px;
  align-items: start;
}

.sec-h {
  margin: 0 0 14px;
  font-size: 14px;
}

.stat-row {
  display: flex;
  justify-content: space-between;
  padding: 7px 0;
  font-size: 13px;
  color: var(--mut);
  border-bottom: 1px dashed var(--line);
}

.stat-row b {
  color: var(--txt);
  font-family: var(--mono);
}

@media (max-width: 900px) {
  .layout {
    grid-template-columns: 1fr;
  }
}
</style>
