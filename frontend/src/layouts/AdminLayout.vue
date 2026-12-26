<template>
  <div class="admin-shell">
    <aside class="side" :class="{ open: sideOpen }">
      <div class="side-top">
        <BrandLogo light />
      </div>
      <div class="side-tag">运营管理后台</div>
      <nav class="menu" aria-label="后台菜单">
        <template v-for="group in groups" :key="group.title">
          <div class="menu-title">{{ group.title }}</div>
          <router-link
            v-for="item in group.items"
            :key="item.path"
            :to="item.path"
            class="menu-item"
            :class="{ active: route.path === item.path }"
            @click="sideOpen = false"
          >
            <el-icon :size="17"><component :is="item.icon" /></el-icon>
            <span>{{ item.label }}</span>
            <span v-if="item.badge && badges[item.badge] > 0" class="badge num">{{ badges[item.badge] }}</span>
          </router-link>
        </template>
      </nav>
      <div class="side-foot">
        <router-link to="/" class="side-link">
          <el-icon :size="16"><Monitor /></el-icon>返回前台首页
        </router-link>
      </div>
    </aside>
    <div v-if="sideOpen" class="side-mask" @click="sideOpen = false"></div>

    <div class="admin-main">
      <header class="topbar">
        <button class="menu-toggle" type="button" aria-label="展开菜单" @click="sideOpen = !sideOpen">
          <el-icon :size="19"><Fold /></el-icon>
        </button>
        <div class="crumb">
          <span>管理后台</span><i>/</i><strong>{{ route.meta.title }}</strong>
        </div>
        <div class="top-right">
          <span class="top-date num">{{ todayText }}</span>
          <el-dropdown trigger="click" @command="onCommand">
            <button class="user-chip" type="button">
              <UserAvatar :avatar="auth.user?.avatar" :size="30" />
              <span class="user-name">{{ auth.displayName }}</span>
              <el-icon :size="12"><ArrowDown /></el-icon>
            </button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="home">返回前台</el-dropdown-item>
                <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>
      <main class="admin-content">
        <router-view />
      </main>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, watch, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import BrandLogo from '@/components/BrandLogo.vue'
import UserAvatar from '@/components/UserAvatar.vue'
import { useAuthStore } from '@/stores/auth'
import { adminApi } from '@/api'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const sideOpen = ref(false)

const groups = [
  {
    title: '概览',
    items: [{ path: '/admin/dashboard', label: '数据看板', icon: 'DataAnalysis' }]
  },
  {
    title: '运营',
    items: [
      { path: '/admin/orders', label: '订单管理', icon: 'List', badge: 'orders' },
      { path: '/admin/payments', label: '支付流水', icon: 'Wallet' },
      { path: '/admin/reviews', label: '评价管理', icon: 'ChatDotSquare' },
      { path: '/admin/tickets', label: '客服与帮助', icon: 'Service', badge: 'tickets' },
      { path: '/admin/announcements', label: '公告管理', icon: 'Bell' }
    ]
  },
  {
    title: '资产',
    items: [
      { path: '/admin/computers', label: '电脑管理', icon: 'Monitor' },
      { path: '/admin/categories', label: '分类管理', icon: 'Grid' },
      { path: '/admin/maintenance', label: '运维管理', icon: 'Tools' }
    ]
  },
  {
    title: '用户',
    items: [{ path: '/admin/users', label: '用户管理', icon: 'User' }]
  }
]

const badges = reactive({ orders: 0, tickets: 0 })
const todayText = new Date().toLocaleDateString('zh-CN', { year: 'numeric', month: '2-digit', day: '2-digit', weekday: 'short' })

async function loadBadges() {
  try {
    const data = await adminApi.dashboard()
    const ov = data.overview || {}
    badges.orders = Number(ov.pendingReviewCount || 0) + Number(ov.pendingReturnCount || 0)
    badges.tickets = Number(ov.openTickets || 0)
  } catch (e) {
    // 忽略角标加载失败
  }
}

onMounted(loadBadges)
watch(() => route.path, loadBadges)

async function onCommand(cmd) {
  if (cmd === 'home') router.push('/')
  if (cmd === 'logout') {
    await auth.logout()
    ElMessage.success('已退出登录')
    router.push('/login')
  }
}
</script>

<style scoped>
.admin-shell {
  display: flex;
  min-height: 100vh;
  background: var(--paper);
}
.side {
  width: 238px;
  flex-shrink: 0;
  background: var(--ink);
  color: rgba(255, 255, 255, 0.72);
  display: flex;
  flex-direction: column;
  position: sticky;
  top: 0;
  height: 100vh;
  overflow-y: auto;
  z-index: 70;
}
.side-top {
  padding: 22px 20px 8px;
}
.side-tag {
  padding: 0 22px 10px;
  font-size: 11px;
  letter-spacing: 0.14em;
  color: rgba(255, 255, 255, 0.36);
  font-weight: 600;
}
.menu {
  flex: 1;
  padding: 4px 12px 16px;
}
.menu-title {
  padding: 14px 10px 6px;
  font-size: 11px;
  font-weight: 600;
  letter-spacing: 0.1em;
  color: rgba(255, 255, 255, 0.34);
}
.menu-item {
  display: flex;
  align-items: center;
  gap: 10px;
  height: 42px;
  padding: 0 12px;
  margin-bottom: 3px;
  border-radius: 10px;
  font-size: 13.5px;
  font-weight: 600;
  color: rgba(255, 255, 255, 0.72);
  transition: background 0.15s ease, color 0.15s ease;
}
.menu-item:hover {
  background: rgba(255, 255, 255, 0.07);
  color: #fff;
}
.menu-item.active {
  background: var(--cobalt);
  color: #fff;
  box-shadow: 0 10px 22px -12px rgba(31, 73, 242, 0.95);
}
.badge {
  margin-left: auto;
  min-width: 20px;
  height: 20px;
  padding: 0 6px;
  border-radius: 999px;
  background: var(--yellow);
  color: var(--ink);
  font-size: 11px;
  font-weight: 700;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}
.side-foot {
  padding: 14px 12px 18px;
  border-top: 1px solid rgba(255, 255, 255, 0.08);
}
.side-link {
  display: flex;
  align-items: center;
  gap: 8px;
  height: 40px;
  padding: 0 12px;
  border-radius: 10px;
  font-size: 13px;
  font-weight: 600;
  color: rgba(255, 255, 255, 0.68);
}
.side-link:hover {
  background: rgba(255, 255, 255, 0.07);
  color: #fff;
}
.admin-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  min-height: 100vh;
}
.topbar {
  height: 64px;
  background: rgba(255, 255, 255, 0.94);
  backdrop-filter: blur(10px);
  border-bottom: 1px solid var(--line);
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 0 26px;
  position: sticky;
  top: 0;
  z-index: 45;
}
.menu-toggle {
  display: none;
  width: 38px;
  height: 38px;
  border-radius: 10px;
  border: 1px solid var(--line);
  background: #fff;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  color: var(--ink-2);
}
.crumb {
  display: flex;
  align-items: center;
  gap: 9px;
  font-size: 13.5px;
  color: var(--ink-3);
}
.crumb i {
  font-style: normal;
  color: var(--ink-4);
}
.crumb strong {
  color: var(--ink);
  font-weight: 800;
  font-size: 15px;
}
.top-right {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: 16px;
}
.top-date {
  font-size: 12.5px;
  color: var(--ink-3);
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
}
.user-chip:hover {
  border-color: var(--ink);
}
.admin-content {
  flex: 1;
  padding: 24px 26px 40px;
  min-width: 0;
}
.side-mask {
  display: none;
}
@media (max-width: 1000px) {
  .side {
    position: fixed;
    left: 0;
    top: 0;
    transform: translateX(-100%);
    transition: transform 0.22s ease;
    height: 100vh;
  }
  .side.open {
    transform: translateX(0);
  }
  .side-mask {
    display: block;
    position: fixed;
    inset: 0;
    background: rgba(18, 22, 28, 0.45);
    z-index: 65;
  }
  .menu-toggle {
    display: inline-flex;
  }
  .admin-content {
    padding: 18px 16px 32px;
  }
  .top-date {
    display: none;
  }
}
@media (max-width: 560px) {
  .user-name {
    display: none;
  }
}
</style>
