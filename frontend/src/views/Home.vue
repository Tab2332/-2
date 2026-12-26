<template>
  <div class="home">
    <!-- ============ Hero ============ -->
    <section class="hero">
      <div class="container hero-grid">
        <div class="hero-copy">
          <div class="hero-kicker"><i></i>电脑租赁 · 按天计费 · 在线预约</div>
          <h1>高性能电脑，<br /><span class="hl">按天租</span>，随时用。</h1>
          <p class="hero-lead">
            从轻薄本到满血游戏本、设计工作站，按天计费、在线预约、极速审核。租金押金明码标价，归还验收后押金原路退回。
          </p>

          <form class="hero-search" role="search" @submit.prevent="goSearch">
            <el-icon :size="19" class="search-ico"><Search /></el-icon>
            <input v-model="keyword" type="search" placeholder="搜索机型、品牌或配置，例如：RTX 4060 / MacBook" aria-label="搜索电脑" />
            <button type="submit" class="btn btn-primary search-btn">找电脑</button>
          </form>
          <div class="hot-words">
            <span>大家在搜</span>
            <button v-for="w in hotWords" :key="w" type="button" @click="quickSearch(w)">{{ w }}</button>
          </div>

          <ul class="hero-points">
            <li><el-icon :size="15"><CircleCheckFilled /></el-icon>30 分钟快速审核</li>
            <li><el-icon :size="15"><CircleCheckFilled /></el-icon>押金验收后原路退回</li>
            <li><el-icon :size="15"><CircleCheckFilled /></el-icon>支持中途续租</li>
          </ul>
        </div>

        <!-- 租赁凭证 -->
        <div class="pass-wrap">
          <div v-if="featured" class="rental-pass">
            <div class="pass-top">
              <span class="pass-label num">RENTAL PASS · 人气 TOP 1</span>
              <span class="barcode" aria-hidden="true"></span>
            </div>
            <div class="pass-body">
              <div class="pass-art">
                <img :src="featured.image" :alt="featured.name" />
                <span class="pass-sticker">TOP<br />1</span>
              </div>
              <div class="pass-title-row">
                <div>
                  <div class="pass-cat">{{ featured.categoryName }} · 已租 {{ featured.rentCount || 0 }} 次</div>
                  <h3>{{ featured.name }}</h3>
                </div>
                <span class="pass-rating num">★ {{ Number(featured.rating || 5).toFixed(1) }}</span>
              </div>
              <div class="pass-specs">
                <span v-for="s in featuredSpecs" :key="s">{{ s }}</span>
              </div>
              <div class="pass-perf"></div>
              <div class="pass-foot">
                <div class="pass-price">
                  <div class="price-line"><span class="cur">¥</span><b class="num">{{ money(featured.dailyRent) }}</b><span class="unit">/天</span></div>
                  <div class="pass-deposit">押金 ¥{{ money(featured.deposit) }} · 随时可续租</div>
                </div>
                <router-link :to="`/computers/${featured.id}`" class="btn btn-ink">立即预约</router-link>
              </div>
            </div>
          </div>
          <div v-else class="rental-pass pass-placeholder">
            <div class="pass-top"><span class="pass-label num">RENTAL PASS</span><span class="barcode"></span></div>
            <div class="pass-body"><el-skeleton :rows="5" animated /></div>
          </div>
        </div>
      </div>
    </section>

    <!-- ============ 分类入口 ============ -->
    <section class="cat-rail">
      <div class="container">
        <div class="cat-panel">
          <router-link v-for="c in categories" :key="c.id" :to="{ path: '/computers', query: { categoryId: c.id } }" class="cat-item">
            <span class="cat-icon">{{ c.icon }}</span>
            <span class="cat-text">
              <strong>{{ c.name }}</strong>
              <span>{{ c.computerCount }} 款在租</span>
            </span>
          </router-link>
          <router-link to="/computers" class="cat-item cat-all">
            <span class="cat-icon">→</span>
            <span class="cat-text">
              <strong>全部机型</strong>
              <span>查看全部电脑</span>
            </span>
          </router-link>
        </div>
      </div>
    </section>

    <!-- ============ 人气之选 ============ -->
    <section class="section">
      <div class="container">
        <div class="section-head">
          <div>
            <h2>人气之选</h2>
            <p class="sub">按真实租赁热度与口碑综合排序，最多人选择的 8 款机型。</p>
          </div>
          <router-link to="/computers" class="section-link">
            查看全部电脑
            <svg viewBox="0 0 16 16" width="14" height="14" aria-hidden="true"><path d="M3 8h9M8.5 4l4 4-4 4" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" /></svg>
          </router-link>
        </div>
        <div v-if="loading" class="pc-grid">
          <div v-for="i in 8" :key="i" class="pc-skeleton"></div>
        </div>
        <div v-else class="pc-grid">
          <ComputerCard v-for="pc in hotList" :key="pc.id" :computer="pc" />
        </div>
      </div>
    </section>

    <!-- ============ 排行榜 + 流程 ============ -->
    <section class="section">
      <div class="container">
        <div class="rank-band">
          <div class="rank-col">
            <div class="rank-head">
              <div>
                <h2>租赁排行榜</h2>
                <p>按累计成交热度实时更新，看看大家最近都在租什么。</p>
              </div>
              <div class="rank-head-side">
                <span class="rank-live"><i></i>实时热度</span>
                <router-link to="/rank" class="rank-more">完整榜单 →</router-link>
              </div>
            </div>
            <div v-if="hotRank.length" class="rank-list">
              <router-link
                v-for="item in hotRank.slice(0, 6)"
                :key="item.computerId"
                :to="`/computers/${item.computerId}`"
                class="rank-row"
                :class="{ first: item.rank === 1 }"
              >
                <span class="rank-no num">{{ String(item.rank).padStart(2, '0') }}</span>
                <img :src="item.image" :alt="item.name" />
                <div class="rank-info">
                  <strong>{{ item.name }}</strong>
                  <span>{{ item.categoryName }} · 已租 {{ item.rentCount }} 次 · 评分 {{ Number(item.rating || 5).toFixed(1) }}</span>
                </div>
                <div class="rank-side">
                  <b class="num">¥{{ money(item.dailyRent) }}<small>/天</small></b>
                  <span class="rank-score num">热度 {{ item.score }}</span>
                </div>
              </router-link>
            </div>
            <div v-else class="rank-empty">排行榜加载中…</div>
          </div>

          <div class="flow-card">
            <h3>租一台电脑，只要四步</h3>
            <ol class="flow-list">
              <li v-for="(s, i) in flow" :key="s.title">
                <span class="flow-no num">{{ String(i + 1).padStart(2, '0') }}</span>
                <div>
                  <strong>{{ s.title }}</strong>
                  <p>{{ s.desc }}</p>
                </div>
              </li>
            </ol>
            <div class="flow-note">
              <span>1 天起租</span><span>支付宝 / 微信模拟支付</span><span>全程订单可追踪</span>
            </div>
          </div>
        </div>
      </div>
    </section>

    <!-- ============ 公告 & 帮助 ============ -->
    <section class="section">
      <div class="container notice-grid">
        <div class="notice-panel">
          <div class="section-head notice-head">
            <div>
              <h2>平台公告</h2>
              <p class="sub">新机上架、规则调整与服务动态。</p>
            </div>
          </div>
          <div v-if="announcements.length" class="notice-list">
            <button v-for="a in announcements" :key="a.id" type="button" class="notice-row" @click="openNotice(a)">
              <span v-if="a.pinned === 1" class="pill pill-yellow">置顶</span>
              <span class="notice-title">{{ a.title }}</span>
              <span class="notice-date num">{{ fmtDate(a.createTime) }}</span>
            </button>
          </div>
          <EmptyBlock v-else compact title="暂无公告" desc="有新的上架或活动信息会第一时间发布在这里。" />
        </div>

        <div class="help-card">
          <div class="help-badge">?</div>
          <h3>选机有疑问？<br />让客服帮你挑。</h3>
          <p>告诉我们预算、用途和租期——写代码、剪视频还是打游戏，客服会推荐最合适的机型，也可以直接提交报修或咨询工单。</p>
          <div class="help-actions">
            <router-link :to="{ path: '/service', query: { tab: 'tickets' } }" class="btn btn-yellow">在线咨询</router-link>
            <router-link to="/service" class="btn help-ghost">常见问题</router-link>
          </div>
          <div class="help-hours">服务时间 9:00 - 21:00 · 工单 7×24 小时受理</div>
        </div>
      </div>
    </section>

    <el-dialog v-model="noticeVisible" width="min(580px, 92vw)" :title="activeNotice?.title">
      <div v-if="activeNotice" class="notice-dialog">
        <div class="notice-meta">
          <span v-if="activeNotice.pinned === 1" class="pill pill-yellow">置顶公告</span>
          <span class="num faint">发布于 {{ fmtDateTimeFull(activeNotice.createTime) }}</span>
        </div>
        <div class="notice-content">{{ activeNotice.content }}</div>
      </div>
      <template #footer>
        <button class="btn btn-ink" type="button" @click="noticeVisible = false">我知道了</button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { computerApi } from '@/api'
import { money, fmtDate, fmtDateTimeFull } from '@/utils/format'
import ComputerCard from '@/components/ComputerCard.vue'
import EmptyBlock from '@/components/EmptyBlock.vue'

const router = useRouter()
const keyword = ref('')
const loading = ref(true)
const hotList = ref([])
const hotRank = ref([])
const categories = ref([])
const announcements = ref([])
const noticeVisible = ref(false)
const activeNotice = ref(null)

const hotWords = ['RTX 4060', 'MacBook', '游戏本', '轻薄本', '设计创作', '台式主机']
const flow = [
  { title: '选机预约', desc: '按用途和预算筛选机型，选择起租日期与天数，提交收货信息。' },
  { title: '支付与审核', desc: '30 分钟内完成租金与押金支付，平台审核后电脑进入租赁期。' },
  { title: '签收使用', desc: '按订单地址签收电脑，租期内可随时申请续租，应还日期自动顺延。' },
  { title: '归还退押', desc: '申请归还并寄回电脑，验机结算后押金扣除应付费用、其余原路退回。' }
]

const featured = computed(() => {
  const top = hotRank.value[0]
  if (top) {
    const found = hotList.value.find((c) => c.id === top.computerId)
    if (found) return found
    return {
      id: top.computerId,
      name: top.name,
      brand: top.brand,
      image: top.image,
      categoryName: top.categoryName,
      dailyRent: top.dailyRent,
      deposit: top.deposit,
      availableStock: top.availableStock,
      rating: top.rating,
      rentCount: top.rentCount
    }
  }
  return hotList.value[0] || null
})

const featuredSpecs = computed(() => {
  const f = featured.value
  if (!f) return []
  if (f.cpu) return [f.cpu, f.gpu || f.ram].filter(Boolean)
  return [`累计成交 ${f.rentCount || 0} 次`, `综合评分 ${Number(f.rating || 5).toFixed(1)}`]
})

function goSearch() {
  const kw = keyword.value.trim()
  router.push({ path: '/computers', query: kw ? { keyword: kw } : {} })
}

function quickSearch(word) {
  keyword.value = word
  goSearch()
}

function openNotice(item) {
  activeNotice.value = item
  noticeVisible.value = true
}

onMounted(async () => {
  try {
    const [rank, hot, cats, notices] = await Promise.all([
      computerApi.hotRank(8),
      computerApi.hot(),
      computerApi.categories(),
      computerApi.announcements()
    ])
    hotRank.value = rank || []
    hotList.value = hot || []
    categories.value = cats || []
    announcements.value = (notices || []).slice(0, 5)
  } catch (e) {
    // 错误提示由拦截器统一处理
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
/* ============ Hero ============ */
.hero {
  position: relative;
  overflow: hidden;
  background: var(--ink);
  color: #fff;
  padding: 54px 0 86px;
}
.hero::before {
  content: '';
  position: absolute;
  inset: 0;
  background-image: linear-gradient(rgba(255, 255, 255, 0.045) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 255, 255, 0.045) 1px, transparent 1px);
  background-size: 46px 46px;
  -webkit-mask-image: linear-gradient(to right, #000 0%, rgba(0, 0, 0, 0.4) 62%, transparent 100%);
  mask-image: linear-gradient(to right, #000 0%, rgba(0, 0, 0, 0.4) 62%, transparent 100%);
  pointer-events: none;
}
.hero::after {
  content: '';
  position: absolute;
  width: 640px;
  height: 640px;
  right: -180px;
  top: -260px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(31, 73, 242, 0.6), transparent 64%);
  pointer-events: none;
}
.hero-grid {
  position: relative;
  z-index: 1;
  display: grid;
  grid-template-columns: 1.06fr 0.94fr;
  gap: 44px;
  align-items: center;
}
.hero-copy {
  animation: rise-in 0.55s ease both;
}
.hero-kicker {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  font-weight: 600;
  letter-spacing: 0.02em;
  color: rgba(255, 255, 255, 0.78);
  padding: 6px 12px 6px 10px;
  border: 1px solid rgba(255, 255, 255, 0.16);
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.04);
}
.hero-kicker i {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: var(--yellow);
  box-shadow: 0 0 0 3px rgba(255, 210, 63, 0.22);
}
.hero h1 {
  margin-top: 20px;
  font-family: var(--font-display);
  font-weight: 900;
  font-size: clamp(36px, 4.8vw, 62px);
  line-height: 1.14;
  letter-spacing: -0.02em;
}
.hl {
  display: inline-block;
  background: var(--yellow);
  color: var(--ink);
  padding: 0 14px 2px;
  margin: 4px 4px 0 2px;
  border-radius: 12px;
  transform: rotate(-1.6deg);
  box-shadow: 6px 6px 0 rgba(31, 73, 242, 0.95);
}
.hero-lead {
  margin-top: 20px;
  max-width: 520px;
  font-size: 15px;
  line-height: 1.85;
  color: rgba(255, 255, 255, 0.7);
}
.hero-search {
  margin-top: 26px;
  max-width: 560px;
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 6px 6px 6px 16px;
  background: #fff;
  border-radius: 16px;
  box-shadow: 0 22px 46px -22px rgba(0, 0, 0, 0.65);
}
.search-ico {
  color: var(--ink-3);
  flex-shrink: 0;
}
.hero-search input {
  flex: 1;
  min-width: 0;
  height: 46px;
  border: none;
  outline: none;
  background: transparent;
  font-size: 14.5px;
  color: var(--ink);
}
.hero-search input::placeholder {
  color: var(--ink-4);
}
.search-btn {
  height: 46px;
  padding: 0 24px;
  border-radius: 12px;
  font-size: 14.5px;
}
.hot-words {
  margin-top: 14px;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  font-size: 12.5px;
  color: rgba(255, 255, 255, 0.48);
}
.hot-words button {
  border: 1px solid rgba(255, 255, 255, 0.16);
  background: transparent;
  color: rgba(255, 255, 255, 0.82);
  padding: 4px 11px;
  border-radius: 999px;
  font-size: 12.5px;
  cursor: pointer;
  transition: border-color 0.15s ease, color 0.15s ease;
}
.hot-words button:hover {
  border-color: var(--yellow);
  color: var(--yellow);
}
.hero-points {
  margin-top: 26px;
  display: flex;
  flex-wrap: wrap;
  gap: 10px 24px;
  font-size: 13px;
  color: rgba(255, 255, 255, 0.74);
}
.hero-points li {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}
.hero-points .el-icon {
  color: var(--yellow);
}

/* ============ 租赁凭证 ============ */
.pass-wrap {
  position: relative;
  display: flex;
  justify-content: center;
  padding: 12px 0;
  animation: pop-in 0.65s 0.08s ease both;
}
.pass-wrap::before {
  content: '';
  position: absolute;
  width: 400px;
  height: 400px;
  max-width: 100%;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  border: 1.5px dashed rgba(255, 255, 255, 0.18);
  border-radius: 50%;
}
.pass-wrap::after {
  content: '';
  position: absolute;
  width: 70px;
  height: 70px;
  right: 8px;
  bottom: 12px;
  background: repeating-linear-gradient(135deg, var(--yellow) 0 7px, transparent 7px 14px);
  border-radius: 12px;
  transform: rotate(8deg);
  opacity: 0.9;
}
.rental-pass {
  position: relative;
  z-index: 1;
  width: min(100%, 418px);
  background: #fff;
  color: var(--ink);
  border-radius: 20px;
  transform: rotate(-2deg);
  box-shadow: 0 34px 64px -26px rgba(0, 0, 0, 0.72);
  transition: transform 0.25s ease;
}
.rental-pass:hover {
  transform: rotate(0deg) translateY(-4px);
}
.pass-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 13px 18px;
  background: var(--yellow);
  border-radius: 20px 20px 0 0;
}
.pass-label {
  font-size: 11.5px;
  font-weight: 700;
  letter-spacing: 0.12em;
  color: var(--ink);
}
.barcode {
  width: 58px;
  height: 14px;
  background: repeating-linear-gradient(90deg, var(--ink) 0 2px, transparent 2px 4px, var(--ink) 4px 7px, transparent 7px 9px);
}
.pass-body {
  padding: 14px 18px 18px;
}
.pass-art {
  position: relative;
  border-radius: 13px;
  overflow: hidden;
  background: var(--paper-2);
  aspect-ratio: 16 / 9.4;
}
.pass-art img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.pass-sticker {
  position: absolute;
  top: 10px;
  right: 10px;
  width: 54px;
  height: 54px;
  border-radius: 50%;
  background: var(--ink);
  color: var(--yellow);
  border: 2.5px solid #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  text-align: center;
  font-family: var(--font-display);
  font-size: 12px;
  font-weight: 700;
  line-height: 1.1;
  transform: rotate(9deg);
  box-shadow: 0 8px 16px -8px rgba(0, 0, 0, 0.5);
}
.pass-title-row {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 10px;
  margin-top: 12px;
}
.pass-cat {
  font-size: 12px;
  color: var(--ink-3);
}
.pass-title-row h3 {
  margin-top: 2px;
  font-size: 19px;
  font-weight: 900;
  line-height: 1.35;
  letter-spacing: -0.01em;
}
.pass-rating {
  flex-shrink: 0;
  padding: 4px 9px;
  border-radius: 8px;
  background: var(--cobalt-soft);
  color: var(--cobalt);
  font-size: 12.5px;
  font-weight: 700;
}
.pass-specs {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 9px;
}
.pass-specs span {
  padding: 3px 8px;
  border-radius: 6px;
  background: var(--paper-2);
  font-size: 11.5px;
  color: var(--ink-2);
  font-weight: 500;
}
.pass-perf {
  position: relative;
  margin: 15px -18px 13px;
  border-top: 1.5px dashed var(--line);
}
.pass-perf::before,
.pass-perf::after {
  content: '';
  position: absolute;
  top: -10px;
  width: 20px;
  height: 20px;
  border-radius: 50%;
  background: var(--ink);
}
.pass-perf::before { left: -10px; }
.pass-perf::after { right: -10px; }
.pass-foot {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 10px;
}
.price-line {
  display: flex;
  align-items: baseline;
  gap: 2px;
  line-height: 1;
}
.price-line .cur {
  font-family: var(--font-display);
  font-size: 16px;
  font-weight: 700;
}
.price-line b {
  font-size: 34px;
  font-weight: 700;
}
.price-line .unit {
  font-size: 12.5px;
  color: var(--ink-3);
}
.pass-deposit {
  margin-top: 5px;
  font-size: 12px;
  color: var(--ink-4);
}
.pass-foot .btn {
  height: 42px;
  padding: 0 18px;
}
.pass-placeholder {
  background: #fff;
  min-height: 380px;
}

/* ============ 分类入口 ============ */
.cat-rail {
  position: relative;
  z-index: 5;
  margin-top: -38px;
}
.cat-panel {
  display: grid;
  grid-template-columns: repeat(6, 1fr);
  gap: 4px;
  padding: 9px;
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 20px;
  box-shadow: 0 26px 50px -36px rgba(18, 22, 28, 0.5);
}
.cat-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 11px 11px;
  border-radius: 14px;
  transition: background 0.15s ease;
  min-width: 0;
}
.cat-item:hover {
  background: var(--paper-2);
}
.cat-icon {
  width: 42px;
  height: 42px;
  border-radius: 12px;
  background: var(--paper);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  flex-shrink: 0;
  transition: background 0.15s ease;
}
.cat-item:hover .cat-icon {
  background: var(--yellow-soft);
}
.cat-text {
  display: flex;
  flex-direction: column;
  min-width: 0;
}
.cat-text strong {
  font-size: 14px;
  font-weight: 800;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.cat-text span {
  font-size: 11.5px;
  color: var(--ink-4);
  white-space: nowrap;
}
.cat-all {
  background: var(--ink);
  color: #fff;
}
.cat-all:hover {
  background: var(--cobalt);
}
.cat-all .cat-icon {
  background: rgba(255, 255, 255, 0.12);
  color: var(--yellow);
  font-family: var(--font-display);
  font-weight: 700;
}
.cat-all:hover .cat-icon {
  background: rgba(255, 255, 255, 0.16);
}
.cat-all .cat-text span {
  color: rgba(255, 255, 255, 0.58);
}

/* ============ 通用 section ============ */
.section {
  padding-top: 62px;
}
.pc-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 20px;
}
.pc-skeleton {
  height: 388px;
  border-radius: 16px;
  background: linear-gradient(90deg, #e7ebef 25%, #f4f6f8 37%, #e7ebef 63%);
  background-size: 400% 100%;
  animation: shimmer 1.3s infinite linear;
}
@keyframes shimmer {
  0% { background-position: 100% 0; }
  100% { background-position: -100% 0; }
}

/* ============ 排行榜 ============ */
.rank-band {
  display: grid;
  grid-template-columns: 1.12fr 0.88fr;
  gap: 34px;
  padding: 34px;
  background: var(--cobalt);
  color: #fff;
  border-radius: 26px;
  position: relative;
  overflow: hidden;
}
.rank-band::before {
  content: '';
  position: absolute;
  right: -120px;
  top: -120px;
  width: 340px;
  height: 340px;
  border-radius: 50%;
  border: 44px solid rgba(255, 255, 255, 0.06);
  pointer-events: none;
}
.rank-col {
  position: relative;
  z-index: 1;
  min-width: 0;
}
.rank-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 18px;
}
.rank-head h2 {
  font-family: var(--font-display);
  font-size: clamp(24px, 2.4vw, 30px);
  font-weight: 900;
  letter-spacing: -0.01em;
}
.rank-head p {
  margin-top: 6px;
  font-size: 13.5px;
  color: rgba(255, 255, 255, 0.72);
}
.rank-head-side {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-shrink: 0;
}
.rank-more {
  display: inline-flex;
  align-items: center;
  height: 28px;
  padding: 0 11px;
  border-radius: 999px;
  background: var(--yellow);
  color: var(--ink);
  font-size: 12px;
  font-weight: 700;
  white-space: nowrap;
  transition: background 0.15s ease;
}
.rank-more:hover {
  background: #fff;
}
.rank-live {
  flex-shrink: 0;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 28px;
  padding: 0 11px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.12);
  font-size: 12px;
  font-weight: 600;
}
.rank-live i {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--yellow);
  animation: pulse 1.8s infinite;
}
@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.35; }
}
.rank-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.rank-row {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 9px 13px 9px 11px;
  border-radius: 13px;
  background: rgba(255, 255, 255, 0.09);
  transition: background 0.15s ease, transform 0.15s ease;
}
.rank-row:hover {
  background: rgba(255, 255, 255, 0.17);
  transform: translateX(3px);
}
.rank-row.first {
  background: #fff;
  color: var(--ink);
}
.rank-row.first:hover {
  background: #fff;
}
.rank-no {
  width: 30px;
  font-size: 20px;
  font-weight: 700;
  color: rgba(255, 255, 255, 0.65);
  flex-shrink: 0;
}
.rank-row.first .rank-no {
  color: var(--cobalt);
}
.rank-row img {
  width: 58px;
  height: 44px;
  object-fit: cover;
  border-radius: 8px;
  flex-shrink: 0;
  background: rgba(255, 255, 255, 0.15);
}
.rank-info {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}
.rank-info strong {
  font-size: 13.5px;
  font-weight: 700;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.rank-info span {
  font-size: 11.5px;
  color: rgba(255, 255, 255, 0.66);
  margin-top: 1px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.rank-row.first .rank-info span {
  color: var(--ink-3);
}
.rank-side {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  flex-shrink: 0;
}
.rank-side b {
  font-size: 15px;
  font-weight: 700;
}
.rank-side b small {
  font-size: 11px;
  font-weight: 500;
  opacity: 0.65;
}
.rank-score {
  margin-top: 1px;
  font-size: 11px;
  color: var(--yellow);
  font-weight: 600;
}
.rank-row.first .rank-score {
  color: var(--cobalt);
}
.rank-empty {
  padding: 40px 0;
  color: rgba(255, 255, 255, 0.7);
}

/* 流程卡片 */
.flow-card {
  position: relative;
  z-index: 1;
  background: #fff;
  color: var(--ink);
  border-radius: 20px;
  padding: 24px 22px 20px;
  align-self: start;
}
.flow-card h3 {
  font-size: 18px;
  font-weight: 900;
  letter-spacing: -0.01em;
}
.flow-list {
  margin-top: 16px;
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.flow-list li {
  display: flex;
  gap: 12px;
  align-items: flex-start;
  position: relative;
}
.flow-list li:not(:last-child)::before {
  content: '';
  position: absolute;
  left: 15px;
  top: 34px;
  bottom: -12px;
  width: 1.5px;
  background: var(--line);
}
.flow-no {
  width: 32px;
  height: 32px;
  border-radius: 10px;
  background: var(--ink);
  color: var(--yellow);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 12.5px;
  font-weight: 700;
  flex-shrink: 0;
}
.flow-list li:nth-child(4) .flow-no {
  background: var(--cobalt);
  color: #fff;
}
.flow-list strong {
  font-size: 14px;
  font-weight: 800;
  display: block;
  margin-top: 3px;
}
.flow-list p {
  margin-top: 2px;
  font-size: 12.5px;
  line-height: 1.65;
  color: var(--ink-3);
}
.flow-note {
  margin-top: 18px;
  padding-top: 14px;
  border-top: 1px dashed var(--line);
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}
.flow-note span {
  padding: 3px 8px;
  border-radius: 6px;
  background: var(--paper-2);
  font-size: 11.5px;
  color: var(--ink-2);
  font-weight: 500;
}

/* ============ 公告 & 帮助 ============ */
.notice-grid {
  display: grid;
  grid-template-columns: 1.35fr 0.65fr;
  gap: 22px;
  align-items: stretch;
}
.notice-panel {
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 22px;
  padding: 26px 26px 14px;
}
.notice-head {
  margin-bottom: 8px;
}
.notice-list {
  display: flex;
  flex-direction: column;
}
.notice-row {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
  padding: 14px 4px;
  background: transparent;
  border: none;
  border-bottom: 1px dashed var(--line-soft);
  text-align: left;
  cursor: pointer;
  color: var(--ink);
  transition: color 0.15s ease;
}
.notice-row:last-child {
  border-bottom: none;
}
.notice-title {
  flex: 1;
  min-width: 0;
  font-size: 14.5px;
  font-weight: 600;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.notice-row:hover .notice-title {
  color: var(--cobalt);
}
.notice-date {
  flex-shrink: 0;
  font-size: 12.5px;
  color: var(--ink-4);
}
.notice-dialog .notice-meta {
  display: flex;
  align-items: center;
  gap: 10px;
  padding-bottom: 12px;
  border-bottom: 1px dashed var(--line);
  font-size: 12.5px;
}
.notice-content {
  margin-top: 14px;
  font-size: 14.5px;
  line-height: 1.95;
  color: var(--ink-2);
  white-space: pre-line;
}
.help-card {
  position: relative;
  overflow: hidden;
  background: var(--ink);
  color: #fff;
  border-radius: 22px;
  padding: 28px 26px 24px;
  display: flex;
  flex-direction: column;
  align-items: flex-start;
}
.help-card::after {
  content: '';
  position: absolute;
  right: -46px;
  bottom: -46px;
  width: 160px;
  height: 160px;
  border-radius: 50%;
  border: 26px solid rgba(255, 210, 63, 0.14);
  pointer-events: none;
}
.help-badge {
  width: 42px;
  height: 42px;
  border-radius: 12px;
  background: var(--yellow);
  color: var(--ink);
  font-family: var(--font-display);
  font-weight: 700;
  font-size: 22px;
  display: flex;
  align-items: center;
  justify-content: center;
  transform: rotate(-6deg);
}
.help-card h3 {
  margin-top: 18px;
  font-size: 22px;
  font-weight: 900;
  line-height: 1.35;
  letter-spacing: -0.01em;
}
.help-card p {
  margin-top: 10px;
  font-size: 13.5px;
  line-height: 1.8;
  color: rgba(255, 255, 255, 0.68);
  position: relative;
  z-index: 1;
}
.help-actions {
  margin-top: 18px;
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  position: relative;
  z-index: 1;
}
.help-ghost {
  background: transparent;
  border-color: rgba(255, 255, 255, 0.24);
  color: #fff;
}
.help-ghost:hover {
  border-color: var(--yellow);
  color: var(--yellow);
}
.help-hours {
  margin-top: auto;
  padding-top: 18px;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.45);
  position: relative;
  z-index: 1;
}

/* ============ 响应式 ============ */
@media (max-width: 1080px) {
  .pc-grid {
    grid-template-columns: repeat(3, 1fr);
  }
  .cat-panel {
    grid-template-columns: repeat(3, 1fr);
  }
}
@media (max-width: 960px) {
  .hero {
    padding: 40px 0 78px;
  }
  .hero-grid {
    grid-template-columns: 1fr;
    gap: 34px;
  }
  .pass-wrap {
    max-width: 460px;
    margin: 0 auto;
    width: 100%;
  }
  .rank-band {
    grid-template-columns: 1fr;
    padding: 24px 20px;
  }
  .notice-grid {
    grid-template-columns: 1fr;
  }
  .help-card {
    min-height: 280px;
  }
}
@media (max-width: 760px) {
  .pc-grid {
    grid-template-columns: repeat(2, 1fr);
    gap: 14px;
  }
  .cat-panel {
    grid-template-columns: repeat(2, 1fr);
  }
  .section {
    padding-top: 44px;
  }
  .hero-search {
    flex-wrap: nowrap;
  }
  .search-btn {
    padding: 0 16px;
  }
  .rank-head {
    flex-direction: column;
  }
  .rental-pass {
    transform: none;
  }
}
@media (max-width: 480px) {
  .pc-grid {
    grid-template-columns: 1fr;
  }
  .pass-foot {
    flex-direction: column;
    align-items: stretch;
  }
  .pass-foot .btn {
    width: 100%;
  }
  .rank-side b {
    font-size: 13.5px;
  }
  .cat-text strong {
    font-size: 13px;
  }
}
</style>
