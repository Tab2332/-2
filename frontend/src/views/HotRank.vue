<template>
  <div class="rank-page">
    <section class="rank-hero">
      <div class="container rank-hero-inner">
        <div class="rank-hero-copy">
          <span class="hero-kicker"><i></i>实时热度 · 每笔成交自动更新</span>
          <h1>人气榜</h1>
          <p>
            按累计成交热度排序：每有一笔订单审核通过，对应机型的热度就 +1。想按预算、品类或品牌挑？
            <router-link to="/computers" class="hero-link">去「找电脑」按条件筛选</router-link>
          </p>
        </div>
        <div class="rank-summary" aria-label="榜单概况">
          <div><b class="num">{{ list.length }}</b><span>上榜机型</span></div>
          <div><b class="num">{{ totalRent }}</b><span>累计成交</span></div>
          <div><b class="num">{{ avgRating }}</b><span>平均评分</span></div>
        </div>
      </div>
    </section>

    <div class="container rank-body">
      <!-- 加载骨架 -->
      <div v-if="loading" class="rank-skeleton" aria-hidden="true">
        <div class="podium">
          <div v-for="i in 3" :key="i" class="sk-card"></div>
        </div>
        <div class="sk-board">
          <div v-for="i in 5" :key="i" class="sk-row"></div>
        </div>
      </div>

      <EmptyBlock
        v-else-if="!list.length"
        title="榜单暂时还没有数据"
        desc="有订单审核通过后，对应机型会自动进入人气榜。也可以先去「找电脑」逛逛全部机型。"
        action-text="去逛全部电脑"
        @action="goList"
      />

      <template v-else>
        <!-- 前三名领奖台 -->
        <section class="podium" aria-label="人气榜前三名">
          <router-link
            v-for="item in podium"
            :key="item.computerId"
            :to="`/computers/${item.computerId}`"
            class="podium-card"
            :class="'pos-' + item.rank"
          >
            <div class="podium-head">
              <span class="podium-no num">{{ String(item.rank).padStart(2, '0') }}</span>
              <span class="podium-label">{{ rankLabel[item.rank] }}</span>
              <span class="podium-heat num">热度 {{ item.score }}</span>
            </div>
            <div class="podium-art">
              <span class="podium-tag num">{{ assetTag(item.computerId) }}</span>
              <img :src="item.image" :alt="item.name" />
              <span class="stock-pill" :class="stockClass(item)"><i></i>{{ stockLabel(item) }}</span>
            </div>
            <div class="podium-body">
              <div class="podium-cat">{{ item.categoryName }} · {{ item.brand }}</div>
              <h2>{{ item.name }}</h2>
              <div class="podium-metrics">
                <div><span>累计成交</span><b class="num">{{ item.rentCount }} 次</b></div>
                <div><span>综合评分</span><b class="num">★ {{ ratingOf(item) }}</b></div>
                <div><span>押金</span><b class="num">¥{{ money(item.deposit) }}</b></div>
              </div>
              <div class="podium-foot">
                <div class="podium-price"><span>¥</span><b class="num">{{ money(item.dailyRent) }}</b><small>/天</small></div>
                <span class="podium-go">{{ stockOf(item) > 0 ? '去预约' : '查看详情' }} →</span>
              </div>
            </div>
          </router-link>
        </section>

        <!-- 第 4 名起 -->
        <section v-if="rest.length" class="board">
          <div class="board-head">
            <div>
              <h2>完整榜单</h2>
              <p>第 {{ rest[0].rank }} 名至第 {{ rest[rest.length - 1].rank }} 名，热度条按榜首热度等比换算。</p>
            </div>
            <router-link to="/computers" class="section-link">
              按条件找电脑
              <svg viewBox="0 0 16 16" width="14" height="14" aria-hidden="true"><path d="M3 8h9M8.5 4l4 4-4 4" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" /></svg>
            </router-link>
          </div>
          <div class="board-list">
            <router-link
              v-for="item in rest"
              :key="item.computerId"
              :to="`/computers/${item.computerId}`"
              class="board-row"
            >
              <span class="row-no num">{{ String(item.rank).padStart(2, '0') }}</span>
              <img class="row-img" :src="item.image" :alt="item.name" loading="lazy" />
              <div class="row-main">
                <strong>{{ item.name }}</strong>
                <span>{{ item.categoryName }} · {{ item.brand }} · {{ assetTag(item.computerId) }}</span>
              </div>
              <div class="row-heat">
                <div class="heat-track"><i :style="{ width: heatWidth(item) }"></i></div>
                <span class="num">热度 {{ item.score }} · 已租 {{ item.rentCount }} 次</span>
              </div>
              <span class="row-rating num">★ {{ ratingOf(item) }}</span>
              <div class="row-price"><b class="num">¥{{ money(item.dailyRent) }}</b><small>/天</small></div>
              <span class="row-stock" :class="stockClass(item)">{{ stockLabel(item) }}</span>
            </router-link>
          </div>
        </section>
      </template>

      <p class="rank-source">
        榜单来自 Redis ZSet <code>rental:hot:rank</code>：member 为电脑 ID，score 为累计成交热度，订单审核通过时 <code>ZINCRBY +1</code>，服务启动时按数据库累计租赁次数校正。
      </p>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { computerApi } from '@/api'
import { assetTag, money } from '@/utils/format'
import EmptyBlock from '@/components/EmptyBlock.vue'

const router = useRouter()

const rankLabel = { 1: '人气冠军', 2: '人气亚军', 3: '人气季军' }

const list = ref([])
const loading = ref(true)

const podium = computed(() => list.value.slice(0, 3))
const rest = computed(() => list.value.slice(3))
const maxScore = computed(() => Math.max(1, ...list.value.map((i) => Number(i.score || 0))))
const totalRent = computed(() => list.value.reduce((sum, i) => sum + Number(i.rentCount || 0), 0))
const avgRating = computed(() => {
  if (!list.value.length) return '—'
  const sum = list.value.reduce((acc, i) => acc + Number(i.rating || 0), 0)
  return (sum / list.value.length).toFixed(1)
})

function ratingOf(item) {
  return Number(item.rating || 5).toFixed(1)
}
function stockOf(item) {
  return Number(item.availableStock || 0)
}
function stockClass(item) {
  const s = stockOf(item)
  return s <= 0 ? 'out' : s <= 3 ? 'low' : 'ok'
}
function stockLabel(item) {
  const s = stockOf(item)
  return s <= 0 ? '已租完' : s <= 3 ? `仅剩 ${s} 台` : `可租 ${s} 台`
}
function heatWidth(item) {
  return Math.max(6, Math.round((Number(item.score || 0) / maxScore.value) * 100)) + '%'
}
function goList() {
  router.push('/computers')
}

async function load() {
  loading.value = true
  try {
    list.value = (await computerApi.hotRank(20)) || []
  } catch (e) {
    list.value = []
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.rank-page {
  padding-bottom: 24px;
}

/* ============ Hero ============ */
.rank-hero {
  position: relative;
  overflow: hidden;
  background: var(--ink);
  color: #fff;
  padding: 38px 0 72px;
}
.rank-hero::before {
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
.rank-hero::after {
  content: '';
  position: absolute;
  width: 560px;
  height: 560px;
  right: -160px;
  top: -240px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(31, 73, 242, 0.6), transparent 64%);
  pointer-events: none;
}
.rank-hero-inner {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 28px;
  flex-wrap: wrap;
}
.rank-hero-copy {
  animation: rise-in 0.5s ease both;
}
.hero-kicker {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  font-weight: 600;
  letter-spacing: 0.02em;
  color: rgba(255, 255, 255, 0.78);
}
.hero-kicker i {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: var(--yellow);
  animation: rank-pulse 1.8s infinite;
}
@keyframes rank-pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.35; }
}
.rank-hero h1 {
  margin-top: 12px;
  font-family: var(--font-display);
  font-weight: 900;
  font-size: clamp(32px, 3.6vw, 46px);
  line-height: 1.1;
  letter-spacing: -0.01em;
}
.rank-hero p {
  margin-top: 12px;
  max-width: 580px;
  font-size: 14px;
  line-height: 1.8;
  color: rgba(255, 255, 255, 0.68);
}
.hero-link {
  color: var(--yellow);
  font-weight: 700;
  text-decoration: underline;
  text-underline-offset: 3px;
  white-space: nowrap;
}
.hero-link:hover {
  color: #fff;
}
.rank-summary {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}
.rank-summary div {
  min-width: 104px;
  padding: 12px 16px;
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.07);
  border: 1px solid rgba(255, 255, 255, 0.1);
  display: flex;
  flex-direction: column;
  gap: 3px;
}
.rank-summary b {
  font-family: var(--font-display);
  font-size: 26px;
  font-weight: 700;
  line-height: 1.1;
  color: #fff;
}
.rank-summary div:first-child b {
  color: var(--yellow);
}
.rank-summary span {
  font-size: 12px;
  color: rgba(255, 255, 255, 0.6);
}

/* ============ 内容区 ============ */
.rank-body {
  position: relative;
  z-index: 1;
  margin-top: -38px;
}

/* ---------- 领奖台 ---------- */
.podium {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 18px;
  align-items: end;
}
.podium-card {
  position: relative;
  display: flex;
  flex-direction: column;
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: 20px;
  overflow: hidden;
  transition: transform 0.18s ease, border-color 0.18s ease, box-shadow 0.18s ease;
}
.podium-card:hover {
  transform: translateY(-4px);
  border-color: var(--ink);
  box-shadow: 0 24px 44px -28px rgba(18, 22, 28, 0.45);
}
.pos-1 {
  order: 2;
  border-color: var(--ink);
  box-shadow: 0 24px 44px -30px rgba(18, 22, 28, 0.5);
}
.pos-2 {
  order: 1;
}
.pos-3 {
  order: 3;
}
.podium-head {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 16px;
  background: var(--paper-2);
  border-bottom: 1px solid var(--line-soft);
}
.pos-1 .podium-head {
  background: var(--yellow);
  border-bottom-color: rgba(18, 22, 28, 0.12);
}
.podium-no {
  font-family: var(--font-display);
  font-size: 24px;
  font-weight: 700;
  line-height: 1;
  color: var(--ink);
}
.pos-2 .podium-no,
.pos-3 .podium-no {
  color: var(--ink-3);
}
.podium-label {
  font-size: 12.5px;
  font-weight: 700;
  color: var(--ink-2);
}
.pos-1 .podium-label {
  color: var(--ink);
}
.podium-heat {
  margin-left: auto;
  padding: 4px 9px;
  border-radius: 999px;
  background: #fff;
  border: 1px solid var(--line);
  font-size: 12px;
  font-weight: 700;
  color: var(--ink-2);
  white-space: nowrap;
}
.pos-1 .podium-heat {
  background: var(--ink);
  border-color: var(--ink);
  color: var(--yellow);
}
.podium-art {
  position: relative;
  aspect-ratio: 16 / 9;
  background: #f3f5f8;
  overflow: hidden;
}
.podium-art img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.4s ease;
}
.podium-card:hover .podium-art img {
  transform: scale(1.035);
}
.podium-tag {
  position: absolute;
  top: 12px;
  right: 12px;
  z-index: 1;
  padding: 2px 7px;
  border-radius: 6px;
  background: rgba(255, 255, 255, 0.72);
  font-size: 11px;
  font-weight: 600;
  color: var(--ink-3);
}
.stock-pill {
  position: absolute;
  left: 12px;
  bottom: 12px;
  z-index: 1;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 26px;
  padding: 0 10px;
  border-radius: 999px;
  background: #fff;
  font-size: 12px;
  font-weight: 700;
  box-shadow: 0 4px 12px -6px rgba(18, 22, 28, 0.3);
}
.stock-pill i {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: currentColor;
}
.stock-pill.ok { color: var(--green); }
.stock-pill.low { color: var(--amber); }
.stock-pill.out { color: var(--red); }
.podium-body {
  display: flex;
  flex-direction: column;
  flex: 1;
  padding: 15px 18px 18px;
}
.podium-cat {
  font-size: 12px;
  color: var(--ink-4);
}
.podium-body h2 {
  margin-top: 4px;
  font-size: 18px;
  font-weight: 800;
  line-height: 1.4;
  color: var(--ink);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.podium-metrics {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 8px;
  margin-top: 12px;
  padding: 10px 0;
  border-top: 1px dashed var(--line);
  border-bottom: 1px dashed var(--line);
}
.podium-metrics div {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}
.podium-metrics span {
  font-size: 11.5px;
  color: var(--ink-4);
}
.podium-metrics b {
  font-family: var(--font-display);
  font-size: 15px;
  font-weight: 700;
  color: var(--ink);
  white-space: nowrap;
}
.podium-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-top: 14px;
}
.podium-price {
  display: flex;
  align-items: baseline;
  gap: 2px;
  line-height: 1;
}
.podium-price span {
  font-family: var(--font-display);
  font-size: 14px;
  font-weight: 700;
  color: var(--ink);
}
.podium-price b {
  font-family: var(--font-display);
  font-size: 28px;
  font-weight: 700;
  color: var(--ink);
}
.podium-price small {
  font-size: 12px;
  color: var(--ink-3);
}
.podium-go {
  display: inline-flex;
  align-items: center;
  height: 34px;
  padding: 0 13px;
  border-radius: 10px;
  background: var(--cobalt-soft);
  color: var(--cobalt);
  font-size: 12.5px;
  font-weight: 700;
  white-space: nowrap;
  transition: background 0.16s ease, color 0.16s ease;
}
.pos-1 .podium-go {
  background: var(--ink);
  color: var(--yellow);
}
.podium-card:hover .podium-go {
  background: var(--cobalt);
  color: #fff;
}
.podium-card.pos-1:hover .podium-go {
  background: var(--ink);
  color: var(--yellow);
}
/* 冠军卡片略高一点，形成领奖台层次 */
@media (min-width: 761px) {
  .pos-1 .podium-art {
    aspect-ratio: 16 / 8.4;
  }
}

/* ---------- 完整榜单 ---------- */
.board {
  margin-top: 30px;
}
.board-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
  margin-bottom: 14px;
}
.board-head h2 {
  font-family: var(--font-display);
  font-size: 22px;
  font-weight: 800;
  letter-spacing: -0.01em;
}
.board-head p {
  margin-top: 4px;
  font-size: 13px;
  color: var(--ink-3);
}
.board-list {
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: 18px;
  overflow: hidden;
}
.board-row {
  display: grid;
  grid-template-columns: 44px 76px minmax(0, 1.5fr) minmax(150px, 1fr) 64px 92px 86px;
  align-items: center;
  gap: 14px;
  padding: 12px 18px;
  border-bottom: 1px solid var(--line-soft);
  transition: background 0.14s ease;
}
.board-row:last-child {
  border-bottom: none;
}
.board-row:hover {
  background: var(--paper-2);
}
.row-no {
  font-family: var(--font-display);
  font-size: 18px;
  font-weight: 700;
  color: var(--ink-3);
  text-align: center;
}
.row-img {
  width: 76px;
  height: 54px;
  border-radius: 10px;
  object-fit: cover;
  background: #f3f5f8;
  border: 1px solid var(--line-soft);
}
.row-main {
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.row-main strong {
  font-size: 14.5px;
  font-weight: 700;
  color: var(--ink);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.row-main span {
  font-size: 12px;
  color: var(--ink-4);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.row-heat {
  display: flex;
  flex-direction: column;
  gap: 5px;
  min-width: 0;
}
.heat-track {
  height: 6px;
  border-radius: 999px;
  background: var(--paper);
  overflow: hidden;
}
.heat-track i {
  display: block;
  height: 100%;
  border-radius: 999px;
  background: linear-gradient(90deg, var(--cobalt), #6f8bff);
}
.row-heat span {
  font-size: 11.5px;
  color: var(--ink-3);
  white-space: nowrap;
}
.row-rating {
  font-family: var(--font-display);
  font-size: 13.5px;
  font-weight: 700;
  color: var(--ink-2);
  white-space: nowrap;
}
.row-price {
  text-align: right;
  white-space: nowrap;
}
.row-price b {
  font-family: var(--font-display);
  font-size: 18px;
  font-weight: 700;
  color: var(--ink);
}
.row-price small {
  margin-left: 1px;
  font-size: 11.5px;
  color: var(--ink-3);
}
.row-stock {
  justify-self: end;
  display: inline-flex;
  align-items: center;
  gap: 5px;
  height: 26px;
  padding: 0 10px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 700;
  white-space: nowrap;
}
.row-stock::before {
  content: '';
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: currentColor;
}
.row-stock.ok {
  background: var(--green-soft);
  color: var(--green);
}
.row-stock.low {
  background: var(--amber-soft);
  color: var(--amber);
}
.row-stock.out {
  background: var(--red-soft);
  color: var(--red);
}

/* ---------- 来源说明 ---------- */
.rank-source {
  margin-top: 22px;
  font-size: 12px;
  line-height: 1.8;
  color: var(--ink-4);
  text-align: center;
}
.rank-source code {
  font-family: var(--font-display);
  padding: 1px 6px;
  border-radius: 5px;
  background: var(--paper-2);
  color: var(--ink-3);
}

/* ---------- 骨架 ---------- */
.sk-card {
  height: 392px;
  border-radius: 20px;
  background: linear-gradient(90deg, #e7ebef 25%, #f4f6f8 37%, #e7ebef 63%);
  background-size: 400% 100%;
  animation: sk-shimmer 1.3s infinite linear;
}
.pos-1.sk-card,
.sk-card:nth-child(2) {
  height: 410px;
}
.sk-board {
  margin-top: 30px;
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: 18px;
  overflow: hidden;
}
.sk-row {
  height: 78px;
  border-bottom: 1px solid var(--line-soft);
  background: linear-gradient(90deg, #eef1f4 25%, #f7f9fb 37%, #eef1f4 63%);
  background-size: 400% 100%;
  animation: sk-shimmer 1.3s infinite linear;
}
.sk-row:last-child {
  border-bottom: none;
}
@keyframes sk-shimmer {
  0% { background-position: 100% 0; }
  100% { background-position: -100% 0; }
}

/* ---------- 响应式 ---------- */
@media (max-width: 1080px) {
  .board-row {
    grid-template-columns: 36px 64px minmax(0, 1.4fr) minmax(120px, 1fr) 84px 82px;
    gap: 12px;
  }
  .row-rating {
    display: none;
  }
  .row-img {
    width: 64px;
    height: 46px;
  }
}
@media (max-width: 760px) {
  .rank-hero {
    padding: 28px 0 64px;
  }
  .rank-summary {
    width: 100%;
  }
  .rank-summary div {
    flex: 1;
    min-width: 0;
  }
  .podium {
    grid-template-columns: 1fr;
  }
  .pos-1,
  .pos-2,
  .pos-3 {
    order: initial;
  }
  .podium-art {
    aspect-ratio: 16 / 8;
  }
  .board-row {
    grid-template-columns: 26px 52px minmax(0, 1fr) auto;
    grid-template-areas:
      "no img main main"
      "no img price stock";
    gap: 4px 10px;
    padding: 10px 12px;
  }
  .row-no {
    grid-area: no;
  }
  .row-img {
    grid-area: img;
    width: 52px;
    height: 40px;
  }
  .row-main {
    grid-area: main;
  }
  .row-main strong {
    font-size: 14px;
  }
  .row-heat {
    display: none;
  }
  .row-price {
    grid-area: price;
    text-align: left;
  }
  .row-stock {
    grid-area: stock;
    padding: 0 8px;
    font-size: 11.5px;
  }
  .row-price b {
    font-size: 15px;
  }
}
</style>
