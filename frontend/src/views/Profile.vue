<template>
  <div class="profile-page">
    <div class="container">
      <div class="page-hero">
        <h1>个人中心</h1>
        <p>管理你的头像、联系方式与登录密码。</p>
      </div>

      <!-- 顶部资料卡 -->
      <section class="profile-banner">
        <div class="pb-main">
          <UserAvatar :avatar="form.avatar" :size="72" />
          <div class="pb-text">
            <h2>{{ profile?.nickname || profile?.username }}</h2>
            <div class="pb-meta">
              <span class="pb-user num">@{{ profile?.username }}</span>
              <span class="pill" :class="profile?.role === 'ADMIN' ? 'pill-yellow' : 'pill-ink'">{{ profile?.role === 'ADMIN' ? '平台管理员' : '普通用户' }}</span>
              <span>加入于 {{ fmtDate(profile?.createTime) }}</span>
            </div>
          </div>
        </div>
        <div class="pb-stats">
          <div><b class="num">{{ profile?.orderCount ?? 0 }}</b><span>累计订单</span></div>
          <div><b class="num">{{ profile?.rentingCount ?? 0 }}</b><span>租赁中</span></div>
          <div><b class="num">{{ profile?.completedCount ?? 0 }}</b><span>已完成</span></div>
          <div><b class="num">¥{{ money(profile?.totalSpent ?? 0) }}</b><span>累计消费</span></div>
          <div><b class="num">{{ profile?.favoriteCount ?? 0 }}</b><span>收藏机型</span></div>
        </div>
      </section>

      <div class="quick-links">
        <router-link to="/orders" class="ql-item"><span>📦</span><div><strong>我的订单</strong><small>查看进度、续租与归还</small></div></router-link>
        <router-link to="/favorites" class="ql-item"><span>⭐</span><div><strong>我的收藏</strong><small>已收藏的机型</small></div></router-link>
        <router-link to="/service" class="ql-item"><span>🎧</span><div><strong>服务中心</strong><small>常见问题与在线工单</small></div></router-link>
      </div>

      <div class="profile-grid">
        <!-- 基本资料 -->
        <section class="panel pf-card">
          <div class="pf-head">
            <h3>基本资料</h3>
            <span>修改后立即生效</span>
          </div>
          <el-form ref="profileFormRef" :model="form" :rules="profileRules" label-position="top">
            <el-form-item label="选择头像">
              <div class="avatar-picker">
                <button
                  v-for="a in AVATARS"
                  :key="a.key"
                  type="button"
                  class="avatar-opt"
                  :class="{ active: form.avatar === a.key }"
                  :style="{ background: a.bg, color: a.color || '#12161c' }"
                  :title="a.label"
                  @click="form.avatar = a.key"
                >{{ a.emoji }}</button>
              </div>
            </el-form-item>
            <div class="form-two">
              <el-form-item label="昵称" prop="nickname">
                <el-input v-model="form.nickname" maxlength="30" placeholder="请输入昵称" />
              </el-form-item>
              <el-form-item label="性别">
                <el-select v-model="form.gender" style="width: 100%">
                  <el-option :value="0" label="暂不透露" />
                  <el-option :value="1" label="男" />
                  <el-option :value="2" label="女" />
                </el-select>
              </el-form-item>
            </div>
            <div class="form-two">
              <el-form-item label="手机号" prop="phone">
                <el-input v-model="form.phone" maxlength="11" placeholder="用于接收订单通知（选填）" />
              </el-form-item>
              <el-form-item label="邮箱" prop="email">
                <el-input v-model="form.email" maxlength="100" placeholder="用于接收电子发票（选填）" />
              </el-form-item>
            </div>
            <div class="pf-actions">
              <button type="button" class="btn btn-primary" :disabled="savingProfile" @click="saveProfile">{{ savingProfile ? '保存中…' : '保存资料' }}</button>
              <span class="pf-hint">用户名 @{{ profile?.username }} 注册后不可修改</span>
            </div>
          </el-form>
        </section>

        <!-- 修改密码 -->
        <section class="panel pf-card">
          <div class="pf-head">
            <h3>修改密码</h3>
            <span>修改后需重新登录</span>
          </div>
          <el-form ref="pwdFormRef" :model="pwdForm" :rules="pwdRules" label-position="top">
            <el-form-item label="原密码" prop="oldPassword">
              <el-input v-model="pwdForm.oldPassword" type="password" show-password placeholder="请输入当前密码" maxlength="20" />
            </el-form-item>
            <el-form-item label="新密码" prop="newPassword">
              <el-input v-model="pwdForm.newPassword" type="password" show-password placeholder="6-20 位新密码" maxlength="20" />
            </el-form-item>
            <el-form-item label="确认新密码" prop="confirmPassword">
              <el-input v-model="pwdForm.confirmPassword" type="password" show-password placeholder="再次输入新密码" maxlength="20" />
            </el-form-item>
            <div class="pf-actions">
              <button type="button" class="btn btn-ink" :disabled="savingPwd" @click="savePassword">{{ savingPwd ? '提交中…' : '确认修改密码' }}</button>
            </div>
          </el-form>
          <div class="pwd-tip">
            <strong>安全提示</strong>
            <p>密码使用 BCrypt 加密存储。修改成功后，当前账号在所有设备上的登录状态都会失效，需要重新登录。</p>
          </div>
        </section>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { userApi } from '@/api'
import { useAuthStore } from '@/stores/auth'
import { AVATARS } from '@/utils/constants'
import { money, fmtDate } from '@/utils/format'
import UserAvatar from '@/components/UserAvatar.vue'

const router = useRouter()
const auth = useAuthStore()

const profile = ref(null)
const savingProfile = ref(false)
const savingPwd = ref(false)
const profileFormRef = ref(null)
const pwdFormRef = ref(null)

const form = reactive({ nickname: '', phone: '', email: '', gender: 0, avatar: 'robot' })
const pwdForm = reactive({ oldPassword: '', newPassword: '', confirmPassword: '' })

const profileRules = {
  nickname: [{ required: true, message: '请输入昵称', trigger: 'blur' }],
  phone: [{ pattern: /^$|^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }],
  email: [{ type: 'email', message: '邮箱格式不正确', trigger: 'blur' }]
}

const pwdRules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, max: 20, message: '新密码长度需为 6-20 位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    {
      validator: (rule, value, callback) => {
        if (value !== pwdForm.newPassword) callback(new Error('两次输入的新密码不一致'))
        else callback()
      },
      trigger: 'blur'
    }
  ]
}

function fillForm(u) {
  profile.value = u
  form.nickname = u.nickname || ''
  form.phone = u.phone || ''
  form.email = u.email || ''
  form.gender = u.gender ?? 0
  form.avatar = u.avatar || 'robot'
}

onMounted(async () => {
  try {
    const u = await auth.refreshProfile()
    if (u) fillForm(u)
  } catch (e) {
    if (auth.user) fillForm(auth.user)
  }
})

async function saveProfile() {
  try {
    await profileFormRef.value.validate()
  } catch (e) {
    return
  }
  savingProfile.value = true
  try {
    const updated = await userApi.updateProfile({
      nickname: form.nickname.trim(),
      phone: form.phone.trim(),
      email: form.email.trim(),
      gender: form.gender,
      avatar: form.avatar
    })
    fillForm(updated)
    auth.setUserLocal(updated)
    ElMessage.success('个人资料已更新')
  } finally {
    savingProfile.value = false
  }
}

async function savePassword() {
  try {
    await pwdFormRef.value.validate()
  } catch (e) {
    return
  }
  savingPwd.value = true
  try {
    await userApi.changePassword({ oldPassword: pwdForm.oldPassword, newPassword: pwdForm.newPassword })
    ElMessage.success('密码修改成功，请使用新密码重新登录')
    auth.reset()
    router.push({ path: '/login', query: { username: profile.value?.username || '' } })
  } finally {
    savingPwd.value = false
  }
}
</script>

<style scoped>
.profile-page {
  padding-bottom: 24px;
}
.profile-banner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  flex-wrap: wrap;
  padding: 26px 28px;
  background: var(--ink);
  color: #fff;
  border-radius: 22px;
  position: relative;
  overflow: hidden;
}
.profile-banner::after {
  content: '';
  position: absolute;
  right: -70px;
  top: -90px;
  width: 280px;
  height: 280px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(31, 73, 242, 0.65), transparent 68%);
  pointer-events: none;
}
.pb-main {
  display: flex;
  align-items: center;
  gap: 16px;
  position: relative;
  z-index: 1;
}
.pb-text h2 {
  font-family: var(--font-display);
  font-size: 24px;
  font-weight: 900;
  line-height: 1.25;
}
.pb-meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 6px;
  font-size: 12.5px;
  color: rgba(255, 255, 255, 0.62);
}
.pb-user {
  font-weight: 600;
  color: rgba(255, 255, 255, 0.85);
}
.pb-stats {
  display: flex;
  gap: 28px;
  flex-wrap: wrap;
  position: relative;
  z-index: 1;
}
.pb-stats div {
  display: flex;
  flex-direction: column;
}
.pb-stats b {
  font-size: 24px;
  font-weight: 700;
  color: var(--yellow);
  line-height: 1.15;
}
.pb-stats span {
  margin-top: 3px;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.58);
}
.quick-links {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 14px;
  margin-top: 16px;
}
.ql-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px 16px;
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 15px;
  transition: border-color 0.15s ease, transform 0.15s ease;
}
.ql-item:hover {
  border-color: var(--ink);
  transform: translateY(-2px);
}
.ql-item > span {
  width: 40px;
  height: 40px;
  border-radius: 11px;
  background: var(--paper-2);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 19px;
  flex-shrink: 0;
}
.ql-item div {
  display: flex;
  flex-direction: column;
}
.ql-item strong {
  font-size: 14px;
  font-weight: 800;
}
.ql-item small {
  font-size: 12px;
  color: var(--ink-4);
}
.profile-grid {
  display: grid;
  grid-template-columns: 1.15fr 0.85fr;
  gap: 20px;
  margin-top: 16px;
  align-items: start;
}
.pf-card {
  padding: 22px 24px 20px;
}
.pf-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 14px;
}
.pf-head h3 {
  font-size: 17px;
  font-weight: 800;
}
.pf-head span {
  font-size: 12px;
  color: var(--ink-4);
}
.avatar-picker {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
.avatar-opt {
  width: 42px;
  height: 42px;
  border-radius: 50%;
  border: 2px solid transparent;
  font-size: 21px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  line-height: 1;
  transition: transform 0.14s ease, box-shadow 0.14s ease;
  padding: 0;
}
.avatar-opt:hover {
  transform: translateY(-2px);
}
.avatar-opt.active {
  border-color: var(--ink);
  box-shadow: 0 0 0 3px var(--yellow);
}
.form-two {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0 16px;
}
.pf-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  margin-top: 4px;
}
.pf-hint {
  font-size: 12px;
  color: var(--ink-4);
}
.pwd-tip {
  margin-top: 18px;
  padding: 11px 13px;
  border-radius: 11px;
  background: var(--yellow-soft);
}
.pwd-tip strong {
  font-size: 12px;
  font-weight: 800;
  color: #7a5200;
}
.pwd-tip p {
  margin-top: 3px;
  font-size: 12px;
  line-height: 1.65;
  color: #7a5a18;
}
@media (max-width: 900px) {
  .profile-grid {
    grid-template-columns: 1fr;
  }
  .quick-links {
    grid-template-columns: 1fr;
  }
}
@media (max-width: 560px) {
  .form-two {
    grid-template-columns: 1fr;
  }
  .profile-banner {
    padding: 20px 18px;
  }
  .pb-stats {
    gap: 18px;
  }
}
</style>
