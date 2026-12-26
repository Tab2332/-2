<template>
  <div class="login-page">
    <!-- 左侧品牌区 -->
    <section class="brand-side">
      <div class="bs-top">
        <BrandLogo light />
      </div>
      <div class="bs-mid">
        <div class="bs-kicker"><i></i>电脑租赁 · 按天计费 · 在线预约</div>
        <h1>把想要的电脑，<br /><span class="hl">按天租</span>下来。</h1>
        <p class="bs-lead">从轻薄本到满血游戏本、设计工作站，极客租让高性能设备触手可及。透明计费、极速审核，用完即还，押金安心退。</p>
        <ul class="bs-points">
          <li><span>01</span><div><strong>12 款主流机型，5 大品类</strong><em>覆盖学习、办公、游戏与设计创作</em></div></li>
          <li><span>02</span><div><strong>租金押金透明，30 分钟极速审核</strong><em>支付、审核、发货状态全程可追踪</em></div></li>
          <li><span>03</span><div><strong>续租、归还、评价全流程在线</strong><em>到期前一键续租，归还验收后押金原路退回</em></div></li>
        </ul>
      </div>
      <div class="bs-bottom">
        <div class="bs-stats">
          <div><b class="num">12</b><span>款在租机型</span></div>
          <div><b class="num">5</b><span>大品类</span></div>
          <div><b class="num">4.8</b><span>平均口碑分</span></div>
        </div>
        <span>© 2026 极客租 GeekRent · 毕业设计演示系统</span>
      </div>
    </section>

    <!-- 右侧表单区 -->
    <section class="auth-side">
      <router-link to="/" class="back-home">
        <svg viewBox="0 0 16 16" width="14" height="14" aria-hidden="true"><path d="M13 8H4M7.5 4l-4 4 4 4" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" /></svg>
        返回首页
      </router-link>

      <div class="auth-box">
        <div class="auth-tabs" role="tablist">
          <button type="button" role="tab" :aria-selected="tab === 'login'" :class="{ active: tab === 'login' }" @click="switchTab('login')">登录</button>
          <button type="button" role="tab" :aria-selected="tab === 'register'" :class="{ active: tab === 'register' }" @click="switchTab('register')">注册</button>
        </div>

        <!-- 登录 -->
        <template v-if="tab === 'login'">
          <h2>欢迎回来</h2>
          <p class="auth-sub">登录你的极客租账号，继续预约与管理订单。</p>
          <el-form ref="loginFormRef" :model="loginForm" :rules="loginRules" class="auth-form" @submit.prevent="submitLogin">
            <el-form-item prop="username">
              <el-input v-model="loginForm.username" size="large" placeholder="用户名" maxlength="20" autocomplete="username">
                <template #prefix><el-icon><User /></el-icon></template>
              </el-input>
            </el-form-item>
            <el-form-item prop="password">
              <el-input v-model="loginForm.password" size="large" type="password" show-password placeholder="密码" maxlength="20" autocomplete="current-password" @keyup.enter="submitLogin">
                <template #prefix><el-icon><Lock /></el-icon></template>
              </el-input>
            </el-form-item>
            <el-form-item prop="captchaCode">
              <div class="captcha-row">
                <el-input v-model="loginForm.captchaCode" size="large" placeholder="计算结果" maxlength="4" @keyup.enter="submitLogin">
                  <template #prefix><el-icon><Key /></el-icon></template>
                </el-input>
                <button type="button" class="captcha-box" title="点击刷新验证码" :disabled="captchaLoading" @click="loadCaptcha">
                  <img v-if="captcha.image" :src="captcha.image" alt="图形验证码" />
                  <span v-else>加载中…</span>
                </button>
              </div>
            </el-form-item>
            <button type="submit" class="btn btn-primary btn-lg auth-submit" :disabled="submitting">
              {{ submitting ? '登录中…' : '登 录' }}
            </button>
          </el-form>

          <div class="demo-box">
            <div class="demo-title"><strong>演示账号</strong><span>点击即可填入，再输入右侧验证码结果</span></div>
            <div class="demo-list">
              <button type="button" class="demo-acc" @click="fillDemo('zhangsan', '123456')">
                <UserAvatar avatar="fox" :size="30" />
                <div><strong>普通用户</strong><em class="num">zhangsan / 123456</em></div>
              </button>
              <button type="button" class="demo-acc" @click="fillDemo('admin', 'admin123')">
                <UserAvatar avatar="robot" :size="30" />
                <div><strong>管理员</strong><em class="num">admin / admin123</em></div>
              </button>
            </div>
          </div>
          <p class="auth-foot">还没有账号？<button type="button" @click="switchTab('register')">立即注册</button></p>
        </template>

        <!-- 注册 -->
        <template v-else>
          <h2>创建账号</h2>
          <p class="auth-sub">注册后即可在线预约电脑、管理订单与提交服务工单。</p>
          <el-form ref="registerFormRef" :model="registerForm" :rules="registerRules" class="auth-form" @submit.prevent="submitRegister">
            <div class="auth-grid">
              <el-form-item prop="username">
                <el-input v-model="registerForm.username" size="large" placeholder="用户名（3-20 位字母、数字、下划线）" maxlength="20" autocomplete="off">
                  <template #prefix><el-icon><User /></el-icon></template>
                </el-input>
              </el-form-item>
              <el-form-item prop="nickname">
                <el-input v-model="registerForm.nickname" size="large" placeholder="昵称（选填）" maxlength="30">
                  <template #prefix><el-icon><Postcard /></el-icon></template>
                </el-input>
              </el-form-item>
            </div>
            <div class="auth-grid">
              <el-form-item prop="password">
                <el-input v-model="registerForm.password" size="large" type="password" show-password placeholder="密码（6-20 位）" maxlength="20" autocomplete="new-password">
                  <template #prefix><el-icon><Lock /></el-icon></template>
                </el-input>
              </el-form-item>
              <el-form-item prop="confirmPassword">
                <el-input v-model="registerForm.confirmPassword" size="large" type="password" show-password placeholder="确认密码" maxlength="20" autocomplete="new-password">
                  <template #prefix><el-icon><Lock /></el-icon></template>
                </el-input>
              </el-form-item>
            </div>
            <div class="auth-grid">
              <el-form-item prop="phone">
                <el-input v-model="registerForm.phone" size="large" placeholder="手机号（选填）" maxlength="11">
                  <template #prefix><el-icon><Iphone /></el-icon></template>
                </el-input>
              </el-form-item>
              <el-form-item prop="email">
                <el-input v-model="registerForm.email" size="large" placeholder="邮箱（选填）" maxlength="100">
                  <template #prefix><el-icon><Message /></el-icon></template>
                </el-input>
              </el-form-item>
            </div>
            <el-form-item prop="captchaCode">
              <div class="captcha-row">
                <el-input v-model="registerForm.captchaCode" size="large" placeholder="计算结果" maxlength="4" @keyup.enter="submitRegister">
                  <template #prefix><el-icon><Key /></el-icon></template>
                </el-input>
                <button type="button" class="captcha-box" title="点击刷新验证码" :disabled="captchaLoading" @click="loadCaptcha">
                  <img v-if="captcha.image" :src="captcha.image" alt="图形验证码" />
                  <span v-else>加载中…</span>
                </button>
              </div>
            </el-form-item>
            <button type="submit" class="btn btn-primary btn-lg auth-submit" :disabled="submitting">
              {{ submitting ? '注册中…' : '注册账号' }}
            </button>
          </el-form>
          <p class="auth-foot">已有账号？<button type="button" @click="switchTab('login')">直接登录</button></p>
        </template>
      </div>
    </section>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { authApi } from '@/api'
import { useAuthStore } from '@/stores/auth'
import BrandLogo from '@/components/BrandLogo.vue'
import UserAvatar from '@/components/UserAvatar.vue'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const tab = ref(route.query.mode === 'register' ? 'register' : 'login')
const submitting = ref(false)
const captchaLoading = ref(false)
const captcha = reactive({ uuid: '', image: '' })

const loginFormRef = ref(null)
const registerFormRef = ref(null)

const loginForm = reactive({ username: '', password: '', captchaCode: '' })
const registerForm = reactive({
  username: '',
  nickname: '',
  password: '',
  confirmPassword: '',
  phone: '',
  email: '',
  captchaCode: ''
})

const loginRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
  captchaCode: [{ required: true, message: '请输入验证码计算结果', trigger: 'blur' }]
}

const registerRules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { pattern: /^[a-zA-Z0-9_]{3,20}$/, message: '用户名需为 3-20 位字母、数字或下划线', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 20, message: '密码长度需为 6-20 位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    {
      validator: (rule, value, callback) => {
        if (value !== registerForm.password) callback(new Error('两次输入的密码不一致'))
        else callback()
      },
      trigger: 'blur'
    }
  ],
  phone: [{ pattern: /^$|^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }],
  email: [{ type: 'email', message: '邮箱格式不正确', trigger: 'blur' }],
  captchaCode: [{ required: true, message: '请输入验证码计算结果', trigger: 'blur' }]
}

async function loadCaptcha() {
  if (captchaLoading.value) return
  captchaLoading.value = true
  try {
    const res = await authApi.captcha()
    captcha.uuid = res.uuid
    captcha.image = res.image
    loginForm.captchaCode = ''
    registerForm.captchaCode = ''
  } catch (e) {
    captcha.image = ''
  } finally {
    captchaLoading.value = false
  }
}

function switchTab(next) {
  if (tab.value === next) return
  tab.value = next
  loadCaptcha()
}

function fillDemo(username, password) {
  loginForm.username = username
  loginForm.password = password
  ElMessage.info('已填入演示账号，请输入验证码完成登录')
}

async function submitLogin() {
  if (submitting.value) return
  try {
    await loginFormRef.value.validate()
  } catch (e) {
    return
  }
  submitting.value = true
  try {
    const user = await auth.login({
      username: loginForm.username.trim(),
      password: loginForm.password,
      captchaUuid: captcha.uuid,
      captchaCode: loginForm.captchaCode.trim()
    })
    ElMessage.success(`欢迎回来，${user.nickname || user.username}`)
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : ''
    if (user.role === 'ADMIN') {
      router.replace(redirect.startsWith('/admin') ? redirect : '/admin/dashboard')
    } else {
      router.replace(redirect && !redirect.startsWith('/admin') && !redirect.startsWith('/login') ? redirect : '/')
    }
  } catch (e) {
    // 验证码一次性使用，失败后刷新
    loadCaptcha()
  } finally {
    submitting.value = false
  }
}

async function submitRegister() {
  if (submitting.value) return
  try {
    await registerFormRef.value.validate()
  } catch (e) {
    return
  }
  submitting.value = true
  try {
    await authApi.register({
      username: registerForm.username.trim(),
      nickname: registerForm.nickname.trim(),
      password: registerForm.password,
      phone: registerForm.phone.trim(),
      email: registerForm.email.trim(),
      captchaUuid: captcha.uuid,
      captchaCode: registerForm.captchaCode.trim()
    })
    ElMessage.success('注册成功，请使用新账号登录')
    loginForm.username = registerForm.username.trim()
    loginForm.password = ''
    tab.value = 'login'
    loadCaptcha()
  } catch (e) {
    loadCaptcha()
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  if (typeof route.query.username === 'string') {
    loginForm.username = route.query.username
  }
  loadCaptcha()
})
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: grid;
  grid-template-columns: 1.02fr 0.98fr;
  background: #fff;
}
.brand-side {
  position: relative;
  overflow: hidden;
  background: var(--ink);
  color: #fff;
  padding: 40px 52px 34px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  min-height: 100vh;
}
.brand-side::before {
  content: '';
  position: absolute;
  inset: 0;
  background-image: linear-gradient(rgba(255, 255, 255, 0.045) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 255, 255, 0.045) 1px, transparent 1px);
  background-size: 46px 46px;
  -webkit-mask-image: linear-gradient(to bottom, #000, rgba(0, 0, 0, 0.25));
  mask-image: linear-gradient(to bottom, #000, rgba(0, 0, 0, 0.25));
  pointer-events: none;
}
.brand-side::after {
  content: '';
  position: absolute;
  width: 620px;
  height: 620px;
  right: -240px;
  top: -160px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(31, 73, 242, 0.6), transparent 64%);
  pointer-events: none;
}
.bs-top,
.bs-mid,
.bs-bottom {
  position: relative;
  z-index: 1;
}
.bs-mid {
  padding: 30px 0;
}
.bs-kicker {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 6px 12px 6px 10px;
  border-radius: 999px;
  border: 1px solid rgba(255, 255, 255, 0.16);
  font-size: 12.5px;
  font-weight: 600;
  color: rgba(255, 255, 255, 0.78);
}
.bs-kicker i {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: var(--yellow);
}
.bs-mid h1 {
  margin-top: 22px;
  font-family: var(--font-display);
  font-size: clamp(36px, 4.2vw, 56px);
  font-weight: 900;
  line-height: 1.16;
  letter-spacing: -0.02em;
}
.hl {
  display: inline-block;
  background: var(--yellow);
  color: var(--ink);
  padding: 0 14px 2px;
  border-radius: 12px;
  transform: rotate(-1.6deg);
  box-shadow: 6px 6px 0 rgba(31, 73, 242, 0.95);
}
.bs-lead {
  margin-top: 20px;
  max-width: 460px;
  font-size: 14.5px;
  line-height: 1.85;
  color: rgba(255, 255, 255, 0.68);
}
.bs-points {
  margin-top: 32px;
  display: flex;
  flex-direction: column;
  gap: 16px;
  max-width: 440px;
}
.bs-points li {
  display: flex;
  gap: 13px;
  align-items: flex-start;
}
.bs-points li > span {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.08);
  border: 1px solid rgba(255, 255, 255, 0.12);
  color: var(--yellow);
  font-family: var(--font-display);
  font-size: 12px;
  font-weight: 700;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}
.bs-points strong {
  display: block;
  font-size: 14.5px;
  font-weight: 700;
  line-height: 1.45;
}
.bs-points em {
  display: block;
  margin-top: 2px;
  font-style: normal;
  font-size: 12.5px;
  color: rgba(255, 255, 255, 0.52);
}
.bs-bottom {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.4);
}
.bs-stats {
  display: flex;
  gap: 26px;
}
.bs-stats div {
  display: flex;
  flex-direction: column;
}
.bs-stats b {
  font-size: 22px;
  font-weight: 700;
  color: #fff;
  line-height: 1.1;
}
.bs-stats span {
  margin-top: 3px;
  font-size: 11.5px;
  color: rgba(255, 255, 255, 0.46);
}

/* 右侧 */
.auth-side {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 56px 32px 40px;
  background: #fff;
}
.back-home {
  position: absolute;
  top: 26px;
  right: 32px;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  font-weight: 600;
  color: var(--ink-3);
  padding: 7px 11px;
  border-radius: 9px;
}
.back-home:hover {
  background: var(--paper-2);
  color: var(--ink);
}
.auth-box {
  width: 100%;
  max-width: 430px;
}
.auth-tabs {
  display: inline-flex;
  gap: 4px;
  padding: 4px;
  border-radius: 12px;
  background: var(--paper);
  margin-bottom: 24px;
}
.auth-tabs button {
  height: 36px;
  padding: 0 22px;
  border: none;
  border-radius: 9px;
  background: transparent;
  font-size: 14px;
  font-weight: 700;
  color: var(--ink-3);
  cursor: pointer;
  transition: background 0.15s ease, color 0.15s ease;
}
.auth-tabs button.active {
  background: #fff;
  color: var(--ink);
  box-shadow: 0 2px 8px rgba(18, 22, 28, 0.08);
}
.auth-box h2 {
  font-family: var(--font-display);
  font-size: 28px;
  font-weight: 900;
  letter-spacing: -0.01em;
  line-height: 1.25;
}
.auth-sub {
  margin-top: 6px;
  font-size: 13.5px;
  color: var(--ink-3);
}
.auth-form {
  margin-top: 22px;
}
.auth-form :deep(.el-form-item) {
  margin-bottom: 15px;
}
.auth-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0 10px;
}
.auth-form :deep(.el-input__wrapper) {
  padding: 1px 12px;
}
.captcha-row {
  display: flex;
  gap: 10px;
  width: 100%;
}
.captcha-row .el-input {
  flex: 1;
}
.captcha-box {
  width: 132px;
  height: 44px;
  border-radius: 10px;
  border: 1px solid var(--line);
  background: var(--paper-2);
  padding: 0;
  overflow: hidden;
  cursor: pointer;
  flex-shrink: 0;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  color: var(--ink-4);
}
.captcha-box img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.captcha-box:hover {
  border-color: var(--ink);
}
.auth-submit {
  width: 100%;
  height: 48px;
  margin-top: 4px;
  font-size: 15px;
  letter-spacing: 0.04em;
}
.demo-box {
  margin-top: 22px;
  padding: 13px 14px;
  border-radius: 13px;
  background: var(--paper-2);
  border: 1px dashed var(--line);
}
.demo-title {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 9px;
}
.demo-title strong {
  font-size: 12.5px;
  font-weight: 800;
  color: var(--ink-2);
}
.demo-title span {
  font-size: 11px;
  color: var(--ink-4);
}
.demo-list {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px;
}
.demo-acc {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 9px;
  border-radius: 10px;
  border: 1px solid var(--line);
  background: #fff;
  cursor: pointer;
  text-align: left;
  transition: border-color 0.15s ease, transform 0.15s ease;
}
.demo-acc:hover {
  border-color: var(--cobalt);
  transform: translateY(-1px);
}
.demo-acc div {
  display: flex;
  flex-direction: column;
  min-width: 0;
}
.demo-acc strong {
  font-size: 12px;
  font-weight: 700;
  color: var(--ink);
}
.demo-acc em {
  font-style: normal;
  font-size: 10.5px;
  color: var(--ink-3);
  white-space: nowrap;
}
.auth-foot {
  margin-top: 18px;
  text-align: center;
  font-size: 13px;
  color: var(--ink-3);
}
.auth-foot button {
  border: none;
  background: transparent;
  color: var(--cobalt);
  font-weight: 700;
  font-size: 13px;
  cursor: pointer;
  padding: 0 2px;
}
.auth-foot button:hover {
  text-decoration: underline;
}
@media (max-width: 980px) {
  .login-page {
    grid-template-columns: 1fr;
  }
  .brand-side {
    display: none;
  }
  .auth-side {
    min-height: 100vh;
    padding: 70px 20px 36px;
    background: var(--paper);
  }
  .auth-box {
    background: #fff;
    border: 1px solid var(--line);
    border-radius: 20px;
    padding: 26px 22px 24px;
    box-shadow: 0 24px 50px -34px rgba(18, 22, 28, 0.35);
  }
  .back-home {
    top: 20px;
    right: 18px;
  }
}
@media (max-width: 480px) {
  .auth-grid {
    grid-template-columns: 1fr;
  }
  .demo-list {
    grid-template-columns: 1fr;
  }
}
</style>
