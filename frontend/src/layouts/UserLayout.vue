<template>
  <div class="user-shell">
    <header class="nav">
      <div class="container nav-inner">
        <BrandLogo />
        <nav class="nav-links" aria-label="主导航">
          <router-link to="/" :class="{ active: route.path === '/' }">首页</router-link>
          <router-link to="/computers" :class="{ active: route.path.startsWith('/computers') }">找电脑</router-link>
          <router-link to="/rank" :class="{ active: route.path === '/rank' }">人气榜</router-link>
          <router-link to="/service" :class="{ active: route.path === '/service' }">服务中心</router-link>
        </nav>
        <div class="nav-right">
          <template v-if="auth.isLogin">
            <router-link to="/favorites" class="icon-btn" title="我的收藏" aria-label="我的收藏">
              <el-icon :size="17"><Star /></el-icon>
            </router-link>
            <router-link to="/orders" class="nav-order">我的订单</router-link>
            <el-dropdown trigger="click" @command="onCommand">
              <button class="user-chip" type="button">
                <UserAvatar :avatar="auth.user?.avatar" :size="30" />
                <span class="user-name">{{ auth.displayName }}</span>
                <el-icon :size="12"><ArrowDown /></el-icon>
              </button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="profile">个人中心</el-dropdown-item>
                  <el-dropdown-item command="orders">我的订单</el-dropdown-item>
                  <el-dropdown-item command="favorites">我的收藏</el-dropdown-item>
                  <el-dropdown-item v-if="auth.isAdmin" command="admin" divided>管理后台</el-dropdown-item>
                  <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
          <template v-else>
            <router-link :to="{ path: '/login', query: { redirect: route.fullPath } }" class="nav-login">登录</router-link>
            <router-link :to="{ path: '/login', query: { mode: 'register' } }" class="btn btn-primary btn-sm">免费注册</router-link>
          </template>
          <el-dropdown class="mobile-menu" trigger="click" @command="onCommand">
            <button class="icon-btn" type="button" aria-label="打开菜单">
              <el-icon :size="19"><Menu /></el-icon>
            </button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="home">首页</el-dropdown-item>
                <el-dropdown-item command="computers">找电脑</el-dropdown-item>
                <el-dropdown-item command="hot">人气榜</el-dropdown-item>
                <el-dropdown-item command="service">服务中心</el-dropdown-item>
                <el-dropdown-item v-if="auth.isLogin" command="orders" divided>我的订单</el-dropdown-item>
                <el-dropdown-item v-if="auth.isLogin" command="favorites">我的收藏</el-dropdown-item>
                <el-dropdown-item v-if="auth.isLogin" command="profile">个人中心</el-dropdown-item>
                <el-dropdown-item v-if="auth.isAdmin" command="admin">管理后台</el-dropdown-item>
                <el-dropdown-item v-if="auth.isLogin" command="logout" divided>退出登录</el-dropdown-item>
                <el-dropdown-item v-else command="login" divided>登录 / 注册</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </div>
    </header>

    <main class="main">
      <router-view />
    </main>

    <footer class="footer">
      <div class="container">
        <div class="footer-grid">
          <div class="footer-brand">
            <BrandLogo light />
            <p>高性能电脑按天租。透明价格、在线预约、极速审核、押金安心退，让每一台设备都物尽其用。</p>
            <div class="footer-stats">
              <div><b class="num">12</b><span>款在租机型</span></div>
              <div><b class="num">5</b><span>大品类</span></div>
              <div><b class="num">37</b><span>笔演示订单</span></div>
            </div>
          </div>
          <div class="footer-col">
            <h5>快捷入口</h5>
            <router-link to="/">首页</router-link>
            <router-link to="/computers">全部电脑</router-link>
            <router-link to="/rank">人气排行榜</router-link>
            <router-link to="/orders">我的订单</router-link>
          </div>
          <div class="footer-col">
            <h5>租赁服务</h5>
            <router-link to="/computers?sort=priceAsc">按天短租</router-link>
            <router-link to="/service">帮助中心</router-link>
            <router-link to="/service?tab=tickets">在线客服</router-link>
            <router-link to="/service?tab=tickets">故障报修</router-link>
          </div>
          <div class="footer-col footer-contact">
            <h5>联系我们</h5>
            <div class="phone num">400-800-2026</div>
            <p>服务时间 9:00 - 21:00<br />客服中心 7×24 小时受理工单</p>
            <router-link to="/service" class="btn btn-yellow btn-sm footer-cta">前往服务中心</router-link>
          </div>
        </div>
        <div class="footer-bottom">
          <span>© 2026 极客租 GeekRent · 基于 Spring Boot + Redis + Vue 的电脑租赁系统</span>
          <span>毕业设计演示系统，支付、物流与验机均为模拟流程</span>
        </div>
      </div>
    </footer>
  </div>
</template>

<script setup>
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import BrandLogo from '@/components/BrandLogo.vue'
import UserAvatar from '@/components/UserAvatar.vue'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

async function onCommand(cmd) {
  if (cmd === 'home') router.push('/')
  else if (cmd === 'computers') router.push('/computers')
  else if (cmd === 'hot') router.push('/rank')
  else if (cmd === 'service') router.push('/service')
  else if (cmd === 'profile') router.push('/profile')
  else if (cmd === 'orders') router.push('/orders')
  else if (cmd === 'favorites') router.push('/favorites')
  else if (cmd === 'admin') router.push('/admin/dashboard')
  else if (cmd === 'login') router.push({ path: '/login', query: { redirect: route.fullPath } })
  else if (cmd === 'logout') {
    await auth.logout()
    ElMessage.success('已退出登录')
    if (route.meta.requiresAuth) router.push('/')
  }
}
</script>

<style scoped>
.user-shell {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  background: var(--paper);
}
.nav {
  position: sticky;
  top: 0;
  z-index: 60;
  background: rgba(255, 255, 255, 0.92);
  backdrop-filter: blur(14px);
  border-bottom: 1px solid var(--line);
}
.nav-inner {
  height: 68px;
  display: flex;
  align-items: center;
  gap: 34px;
}
.nav-links {
  display: flex;
  align-items: center;
  gap: 4px;
  flex: 1;
}
.nav-links a {
  padding: 8px 15px;
  border-radius: 9px;
  font-size: 14px;
  font-weight: 600;
  color: var(--ink-2);
  transition: background 0.15s ease, color 0.15s ease;
}
.nav-links a:hover {
  background: var(--paper);
  color: var(--ink);
}
.nav-links a.active {
  background: var(--ink);
  color: #fff;
}
.nav-right {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: 10px;
}
.icon-btn {
  width: 38px;
  height: 38px;
  border-radius: 10px;
  border: 1px solid var(--line);
  background: #fff;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  color: var(--ink-2);
  cursor: pointer;
  transition: border-color 0.15s ease, color 0.15s ease;
}
.icon-btn:hover {
  border-color: var(--ink);
  color: var(--ink);
}
.nav-order {
  padding: 8px 11px;
  border-radius: 9px;
  font-weight: 600;
  font-size: 13.5px;
  color: var(--ink-2);
}
.nav-order:hover {
  background: var(--paper);
  color: var(--ink);
}
.nav-login {
  font-weight: 700;
  font-size: 13.5px;
  padding: 8px 10px;
  color: var(--ink-2);
}
.nav-login:hover {
  color: var(--cobalt);
}
.user-chip {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  height: 40px;
  padding: 0 10px 0 5px;
  border: 1px solid var(--line);
  background: #fff;
  border-radius: 999px;
  cursor: pointer;
  font-weight: 600;
  font-size: 13px;
  color: var(--ink);
  transition: border-color 0.15s ease;
}
.user-chip:hover {
  border-color: var(--ink);
}
.user-name {
  max-width: 96px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.mobile-menu {
  display: none;
}
.main {
  flex: 1;
  min-height: 60vh;
}
.footer {
  margin-top: 64px;
  background: var(--ink);
  color: rgba(255, 255, 255, 0.68);
  border-top: 5px solid var(--yellow);
}
.footer-grid {
  display: grid;
  grid-template-columns: 1.7fr 1fr 1fr 1.25fr;
  gap: 40px;
  padding: 48px 0 36px;
}
.footer-brand p {
  margin: 16px 0 18px;
  font-size: 13.5px;
  line-height: 1.8;
  max-width: 360px;
  color: rgba(255, 255, 255, 0.62);
}
.footer-stats {
  display: flex;
  gap: 28px;
}
.footer-stats div {
  display: flex;
  flex-direction: column;
}
.footer-stats b {
  font-size: 24px;
  color: #fff;
  line-height: 1.1;
}
.footer-stats span {
  margin-top: 4px;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.5);
}
.footer-col {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 10px;
}
.footer-col h5 {
  margin: 0 0 6px;
  font-size: 13px;
  font-weight: 800;
  color: #fff;
  letter-spacing: 0.02em;
}
.footer-col a {
  font-size: 13.5px;
  color: rgba(255, 255, 255, 0.64);
  transition: color 0.15s ease;
}
.footer-col a:hover {
  color: var(--yellow);
}
.footer-contact .phone {
  font-size: 22px;
  font-weight: 700;
  color: #fff;
  letter-spacing: 0.01em;
}
.footer-contact p {
  font-size: 12.5px;
  line-height: 1.8;
  color: rgba(255, 255, 255, 0.55);
}
.footer-col .footer-cta {
  margin-top: 4px;
  color: var(--ink);
}
.footer-col .footer-cta:hover {
  color: var(--ink);
}
.footer-bottom {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
  padding: 18px 0 22px;
  border-top: 1px solid rgba(255, 255, 255, 0.1);
  font-size: 12px;
  color: rgba(255, 255, 255, 0.42);
}
@media (max-width: 960px) {
  .nav-links {
    display: none;
  }
  .mobile-menu {
    display: inline-flex;
  }
  .nav-inner {
    gap: 12px;
  }
  .footer-grid {
    grid-template-columns: 1fr 1fr;
    gap: 30px;
  }
}
@media (max-width: 600px) {
  .nav-order,
  .user-name {
    display: none;
  }
  .footer-grid {
    grid-template-columns: 1fr;
  }
  .footer {
    margin-top: 40px;
  }
}
</style>
