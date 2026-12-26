<template>
  <div class="detail-page">
    <div class="container">
      <nav class="crumb" aria-label="面包屑">
        <router-link to="/">首页</router-link><span>/</span>
        <router-link to="/computers">找电脑</router-link><span>/</span>
        <span v-if="pc">{{ pc.categoryName }}</span><span v-if="pc">/</span>
        <b>{{ pc ? pc.name : '电脑详情' }}</b>
      </nav>

      <div v-if="loading" class="detail-grid">
        <div class="sk-art"></div>
        <div class="sk-buy"><el-skeleton :rows="8" animated /></div>
      </div>

      <EmptyBlock
        v-else-if="!pc"
        title="这台电脑暂时找不到了"
        desc="它可能已下架或被移除，去电脑列表看看其他在租机型吧。"
        action-text="返回电脑列表"
        @action="router.push('/computers')"
      />

      <template v-else>
        <div class="detail-grid">
          <!-- 左侧：展示与参数 -->
          <div class="left-col">
            <div class="art-stage">
              <span class="stage-cat">{{ pc.categoryIcon }} {{ pc.categoryName }}</span>
              <span class="stage-tag num">{{ assetTag(pc.id) }}</span>
              <img :src="pc.image" :alt="pc.name" />
              <div class="stage-meta">
                <span><b class="num">{{ pc.rentCount || 0 }}</b> 次成交</span>
                <span><b class="num">{{ pc.viewCount || 0 }}</b> 次浏览</span>
                <span>上架于 {{ fmtDate(pc.createTime) }}</span>
              </div>
            </div>

            <section class="panel desc-card">
              <h2>机型介绍</h2>
              <p class="desc-text">{{ pc.description || '暂无详细介绍' }}</p>
              <div v-if="pc.tagList && pc.tagList.length" class="tag-row">
                <span v-for="t in pc.tagList" :key="t" class="pill pill-info">{{ t }}</span>
              </div>
            </section>

            <section class="panel spec-card">
              <h2>规格参数</h2>
              <dl class="spec-grid">
                <div><dt>品牌</dt><dd>{{ pc.brand }}</dd></div>
                <div><dt>型号</dt><dd>{{ pc.model || '—' }}</dd></div>
                <div><dt>处理器</dt><dd>{{ pc.cpu || '—' }}</dd></div>
                <div><dt>显卡</dt><dd>{{ pc.gpu || '—' }}</dd></div>
                <div><dt>内存</dt><dd>{{ pc.ram || '—' }}</dd></div>
                <div><dt>存储</dt><dd>{{ pc.storage || '—' }}</dd></div>
                <div><dt>屏幕</dt><dd>{{ pc.screen || '—' }}</dd></div>
                <div><dt>操作系统</dt><dd>{{ pc.os || '—' }}</dd></div>
                <div><dt>市场参考价</dt><dd class="num">{{ pc.originalPrice ? '¥' + money(pc.originalPrice) : '—' }}</dd></div>
                <div><dt>资产编号</dt><dd class="num">{{ assetTag(pc.id) }}</dd></div>
              </dl>
              <div class="service-strip">
                <span><el-icon><CircleCheckFilled /></el-icon>发货前全面验机</span>
                <span><el-icon><CircleCheckFilled /></el-icon>租期内支持续租</span>
                <span><el-icon><CircleCheckFilled /></el-icon>验收后押金原路退回</span>
              </div>
            </section>
          </div>

          <!-- 右侧：预约卡片 -->
          <aside class="buy-card">
            <div class="buy-top">
              <span class="buy-brand">{{ pc.brand }} · {{ pc.categoryName }}</span>
              <h1>{{ pc.name }}</h1>
              <div class="buy-rating">
                <el-rate :model-value="Number(pc.rating || 5)" disabled allow-half />
                <b class="num">{{ Number(pc.rating || 5).toFixed(1) }}</b>
                <span class="faint">· {{ pc.reviewCount || 0 }} 条评价 · 已租 {{ pc.rentCount || 0 }} 次</span>
              </div>
            </div>

            <div class="price-box">
              <div class="price-main">
                <span class="cur">¥</span><b class="num">{{ money(pc.dailyRent) }}</b><span class="unit">/天</span>
                <span v-if="pc.originalPrice" class="origin">市场价 ¥{{ money(pc.originalPrice) }}</span>
              </div>
              <div class="price-sub">需付押金 <b class="num">¥{{ money(pc.deposit) }}</b>，归还验收后按规则退还</div>
            </div>

            <div class="stock-box" :class="stockTone">
              <div class="stock-line">
                <span class="stock-label"><i></i>{{ stockText }}</span>
                <span class="num faint">可租 {{ available }} / 共 {{ pc.totalStock ?? available }} 台</span>
              </div>
              <div class="stock-bar"><i :style="{ width: stockPercent + '%' }"></i></div>
            </div>

            <div class="book-form">
              <div class="field">
                <label>起租日期</label>
                <el-date-picker
                  v-model="startDate"
                  type="date"
                  value-format="YYYY-MM-DD"
                  placeholder="选择起租日期"
                  :disabled-date="disabledDate"
                  :clearable="false"
                  style="width: 100%"
                />
              </div>
              <div class="field">
                <label>租赁天数</label>
                <div class="days-row">
                  <el-input-number v-model="days" :min="1" :max="365" controls-position="right" style="width: 128px" />
                  <div class="day-quick">
                    <button v-for="d in [3, 7, 15, 30]" :key="d" type="button" :class="{ active: days === d }" @click="days = d">{{ d }} 天</button>
                  </div>
                </div>
              </div>

              <div class="estimate">
                <div class="est-row"><span>租期</span><b class="num">{{ startDate }} → {{ endDate }}</b></div>
                <div class="est-row"><span>租金（¥{{ money(pc.dailyRent) }} × {{ days }} 天）</span><b class="num">¥{{ money2(estimatedRent) }}</b></div>
                <div class="est-row"><span>押金（归还后退还）</span><b class="num">¥{{ money2(Number(pc.deposit || 0)) }}</b></div>
                <div class="est-row total"><span>下单需支付</span><b class="num">¥{{ money2(estimatedTotal) }}</b></div>
              </div>
            </div>

            <div class="buy-actions">
              <button type="button" class="btn btn-primary btn-lg book-btn" :disabled="available <= 0" @click="goBook">
                {{ available > 0 ? '立即预约' : '暂时租完' }}
              </button>
              <button type="button" class="btn btn-ghost btn-lg fav-btn" :class="{ active: pc.favorited }" @click="toggleFavorite">
                <el-icon :size="17"><StarFilled v-if="pc.favorited" /><Star v-else /></el-icon>
                {{ pc.favorited ? '已收藏' : '收藏' }}
              </button>
            </div>
            <p v-if="available <= 0" class="soldout-tip">该机型当前已全部租出，可以<router-link to="/computers">看看其他在租电脑</router-link>，或稍后再来。</p>
            <div class="buy-help">
              <span>下单后 30 分钟内完成支付，平台审核后安排发货</span>
              <router-link :to="{ path: '/service', query: { tab: 'tickets' } }">咨询客服</router-link>
            </div>
          </aside>
        </div>

        <!-- 评价 -->
        <section class="reviews-section">
          <div class="section-head">
            <div>
              <h2>用户评价</h2>
              <p class="sub">来自完成订单的真实反馈，共 {{ pc.reviewCount || 0 }} 条。</p>
            </div>
            <div v-if="pc.reviewCount" class="score-box">
              <b class="num">{{ Number(pc.rating || 5).toFixed(1) }}</b>
              <div>
                <el-rate :model-value="Number(pc.rating || 5)" disabled allow-half />
                <span>综合评分</span>
              </div>
            </div>
          </div>

          <div v-if="pc.reviews && pc.reviews.length" class="review-grid">
            <article v-for="r in pc.reviews" :key="r.id" class="review-card">
              <div class="review-head">
                <UserAvatar :avatar="r.avatar" :size="38" />
                <div class="review-user">
                  <strong>{{ r.nickname || r.username || '匿名用户' }}</strong>
                  <span class="num">{{ fmtDateTime(r.createTime) }}</span>
                </div>
                <el-rate :model-value="r.rating" disabled />
              </div>
              <p class="review-text">{{ r.content }}</p>
              <div v-if="r.reply" class="review-reply">
                <strong>平台回复</strong>
                <span>{{ r.reply }}</span>
              </div>
            </article>
          </div>
          <EmptyBlock v-else compact title="还没有评价" desc="成为第一个租用并评价这台电脑的人吧。" />
        </section>
      </template>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { computerApi, userApi } from '@/api'
import { useAuthStore } from '@/stores/auth'
import { money, money2, fmtDate, fmtDateTime, assetTag, todayStr, addDays } from '@/utils/format'
import UserAvatar from '@/components/UserAvatar.vue'
import EmptyBlock from '@/components/EmptyBlock.vue'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const loading = ref(true)
const pc = ref(null)
const startDate = ref(todayStr())
const days = ref(3)

function disabledDate(date) {
  const today = new Date()
  today.setHours(0, 0, 0, 0)
  const min = today.getTime()
  const max = min + 90 * 86400000
  const t = date.getTime()
  return t < min || t > max
}

const endDate = computed(() => addDays(startDate.value || todayStr(), days.value || 1))
const estimatedRent = computed(() => Number(pc.value?.dailyRent || 0) * Number(days.value || 0))
const estimatedTotal = computed(() => estimatedRent.value + Number(pc.value?.deposit || 0))

const available = computed(() => Number(pc.value?.availableStock || 0))
const totalStock = computed(() => Number(pc.value?.totalStock || available.value || 0))
const stockPercent = computed(() => (totalStock.value > 0 ? Math.min(100, Math.round((available.value / totalStock.value) * 100)) : 0))
const stockTone = computed(() => (available.value <= 0 ? 'out' : available.value <= 3 ? 'low' : 'ok'))
const stockText = computed(() => (available.value <= 0 ? '当前已租完' : available.value <= 3 ? `库存紧张，仅剩 ${available.value} 台` : `现货充足，可租 ${available.value} 台`))

async function load() {
  loading.value = true
  try {
    pc.value = await computerApi.detail(route.params.id)
    const qDays = Number(route.query.days)
    if (qDays >= 1 && qDays <= 365) days.value = qDays
  } catch (e) {
    pc.value = null
  } finally {
    loading.value = false
  }
}

watch(() => route.params.id, load, { immediate: true })

async function toggleFavorite() {
  if (!auth.isLogin) {
    ElMessage.info('登录后即可收藏喜欢的电脑')
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  const res = await userApi.toggleFavorite(pc.value.id)
  pc.value.favorited = res.favorited
  ElMessage.success(res.favorited ? '已加入收藏' : '已取消收藏')
}

function goBook() {
  if (available.value <= 0) return
  if (!startDate.value) {
    ElMessage.warning('请选择起租日期')
    return
  }
  const target = { path: `/checkout/${pc.value.id}`, query: { startDate: startDate.value, days: days.value } }
  if (!auth.isLogin) {
    ElMessage.info('请先登录后再预约')
    router.push({ path: '/login', query: { redirect: target.path + '?startDate=' + startDate.value + '&days=' + days.value } })
    return
  }
  router.push(target)
}
</script>

<style scoped>
.detail-page {
  padding: 20px 0 10px;
}
.crumb {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 18px;
  font-size: 13px;
  color: var(--ink-3);
}
.crumb a:hover {
  color: var(--cobalt);
}
.crumb b {
  color: var(--ink);
  font-weight: 600;
}
.detail-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.12fr) minmax(0, 0.88fr);
  gap: 24px;
  align-items: start;
}
.sk-art {
  aspect-ratio: 4 / 3;
  border-radius: 22px;
  background: linear-gradient(90deg, #e7ebef 25%, #f4f6f8 37%, #e7ebef 63%);
  background-size: 400% 100%;
  animation: shimmer 1.3s infinite linear;
}
.sk-buy {
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 22px;
  padding: 24px;
}
@keyframes shimmer {
  0% { background-position: 100% 0; }
  100% { background-position: -100% 0; }
}
.art-stage {
  position: relative;
  aspect-ratio: 4 / 3;
  border-radius: 22px;
  overflow: hidden;
  border: 1px solid var(--line);
  background: #f3f5f8;
}
.art-stage::before {
  content: '';
  position: absolute;
  inset: 0;
  background-image: linear-gradient(rgba(18, 22, 28, 0.035) 1px, transparent 1px),
    linear-gradient(90deg, rgba(18, 22, 28, 0.035) 1px, transparent 1px);
  background-size: 36px 36px;
  pointer-events: none;
}
.art-stage img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.stage-cat {
  position: absolute;
  top: 16px;
  left: 16px;
  z-index: 1;
  padding: 6px 12px;
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.92);
  border: 1px solid rgba(18, 22, 28, 0.08);
  font-size: 12.5px;
  font-weight: 700;
  backdrop-filter: blur(6px);
}
.stage-tag {
  position: absolute;
  top: 18px;
  right: 16px;
  z-index: 1;
  padding: 5px 10px;
  border-radius: 8px;
  background: rgba(18, 22, 28, 0.82);
  color: #fff;
  font-size: 12px;
  font-weight: 600;
}
.stage-meta {
  position: absolute;
  left: 16px;
  right: 16px;
  bottom: 14px;
  z-index: 1;
  display: flex;
  flex-wrap: wrap;
  gap: 8px 18px;
  padding: 9px 14px;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.88);
  backdrop-filter: blur(8px);
  font-size: 12px;
  color: var(--ink-3);
}
.stage-meta b {
  color: var(--ink);
  font-weight: 700;
}
.desc-card,
.spec-card {
  margin-top: 18px;
  padding: 22px 24px;
}
.desc-card h2,
.spec-card h2 {
  font-size: 17px;
  font-weight: 800;
  letter-spacing: -0.01em;
}
.desc-text {
  margin-top: 10px;
  font-size: 14px;
  line-height: 1.9;
  color: var(--ink-2);
}
.tag-row {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 14px;
}
.spec-grid {
  margin: 14px 0 0;
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0 28px;
}
.spec-grid > div {
  display: flex;
  justify-content: space-between;
  gap: 14px;
  padding: 10px 0;
  border-bottom: 1px dashed var(--line-soft);
  font-size: 13.5px;
}
.spec-grid dt {
  color: var(--ink-4);
  flex-shrink: 0;
}
.spec-grid dd {
  margin: 0;
  font-weight: 600;
  color: var(--ink);
  text-align: right;
}
.service-strip {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 20px;
  margin-top: 16px;
  font-size: 12.5px;
  color: var(--ink-2);
}
.service-strip span {
  display: inline-flex;
  align-items: center;
  gap: 5px;
}
.service-strip .el-icon {
  color: var(--green);
}

/* 预约卡片 */
.buy-card {
  position: sticky;
  top: 86px;
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 22px;
  padding: 22px 22px 18px;
  box-shadow: 0 24px 50px -38px rgba(18, 22, 28, 0.45);
}
.buy-brand {
  font-size: 12.5px;
  color: var(--ink-3);
  font-weight: 500;
}
.buy-top h1 {
  margin-top: 4px;
  font-family: var(--font-display);
  font-size: 24px;
  font-weight: 900;
  line-height: 1.32;
  letter-spacing: -0.01em;
}
.buy-rating {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 4px 8px;
  margin-top: 8px;
  font-size: 12.5px;
}
.buy-rating b {
  font-size: 14px;
  color: var(--ink);
}
.price-box {
  margin-top: 16px;
  padding: 14px 16px;
  border-radius: 14px;
  background: var(--paper-2);
}
.price-main {
  display: flex;
  align-items: baseline;
  gap: 3px;
  line-height: 1;
  flex-wrap: wrap;
}
.price-main .cur {
  font-family: var(--font-display);
  font-size: 18px;
  font-weight: 700;
}
.price-main b {
  font-size: 38px;
  font-weight: 700;
  color: var(--ink);
}
.price-main .unit {
  font-size: 13px;
  color: var(--ink-3);
}
.price-main .origin {
  margin-left: 8px;
  font-size: 12px;
  color: var(--ink-4);
  text-decoration: line-through;
}
.price-sub {
  margin-top: 6px;
  font-size: 12.5px;
  color: var(--ink-3);
}
.price-sub b {
  color: var(--ink);
}
.stock-box {
  margin-top: 14px;
  padding: 11px 14px;
  border-radius: 13px;
  background: var(--green-soft);
}
.stock-box.low {
  background: var(--amber-soft);
}
.stock-box.out {
  background: var(--red-soft);
}
.stock-line {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  font-size: 12.5px;
}
.stock-label {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-weight: 700;
  color: var(--green);
}
.stock-box.low .stock-label { color: var(--amber); }
.stock-box.out .stock-label { color: var(--red); }
.stock-label i {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: currentColor;
}
.stock-bar {
  margin-top: 8px;
  height: 5px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.7);
  overflow: hidden;
}
.stock-bar i {
  display: block;
  height: 100%;
  border-radius: 999px;
  background: var(--green);
  transition: width 0.3s ease;
}
.stock-box.low .stock-bar i { background: #e09a1f; }
.stock-box.out .stock-bar i { background: var(--red); }
.book-form {
  margin-top: 16px;
  display: flex;
  flex-direction: column;
  gap: 13px;
}
.field label {
  display: block;
  margin-bottom: 6px;
  font-size: 12.5px;
  font-weight: 700;
  color: var(--ink-2);
}
.days-row {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}
.day-quick {
  display: flex;
  gap: 6px;
}
.day-quick button {
  height: 32px;
  padding: 0 10px;
  border-radius: 8px;
  border: 1px solid var(--line);
  background: #fff;
  font-size: 12.5px;
  font-weight: 600;
  color: var(--ink-2);
  cursor: pointer;
}
.day-quick button:hover {
  border-color: var(--ink);
}
.day-quick button.active {
  background: var(--ink);
  border-color: var(--ink);
  color: #fff;
}
.estimate {
  margin-top: 2px;
  padding: 11px 14px;
  border-radius: 13px;
  border: 1px dashed var(--line);
}
.est-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 10px;
  padding: 4px 0;
  font-size: 12.5px;
  color: var(--ink-3);
}
.est-row b {
  color: var(--ink-2);
  font-weight: 600;
}
.est-row.total {
  margin-top: 6px;
  padding-top: 10px;
  border-top: 1px solid var(--line-soft);
  font-size: 13.5px;
  font-weight: 700;
  color: var(--ink);
}
.est-row.total b {
  font-size: 20px;
  font-weight: 700;
  color: var(--ink);
}
.buy-actions {
  display: flex;
  gap: 10px;
  margin-top: 16px;
}
.book-btn {
  flex: 1;
  height: 48px;
}
.fav-btn {
  height: 48px;
  padding: 0 16px;
  flex-shrink: 0;
}
.fav-btn.active {
  border-color: var(--cobalt);
  color: var(--cobalt);
  background: var(--cobalt-soft);
}
.soldout-tip {
  margin-top: 10px;
  font-size: 12.5px;
  color: var(--red);
}
.soldout-tip a {
  color: var(--cobalt);
  font-weight: 600;
  text-decoration: underline;
}
.buy-help {
  margin-top: 14px;
  padding-top: 12px;
  border-top: 1px dashed var(--line-soft);
  display: flex;
  justify-content: space-between;
  gap: 10px;
  font-size: 12px;
  color: var(--ink-4);
}
.buy-help a {
  color: var(--cobalt);
  font-weight: 600;
  flex-shrink: 0;
}

/* 评价 */
.reviews-section {
  margin-top: 52px;
}
.score-box {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 16px;
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 14px;
}
.score-box > b {
  font-size: 34px;
  font-weight: 700;
  line-height: 1;
}
.score-box div {
  display: flex;
  flex-direction: column;
  font-size: 11.5px;
  color: var(--ink-4);
}
.review-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}
.review-card {
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 16px;
  padding: 16px 18px;
}
.review-head {
  display: flex;
  align-items: center;
  gap: 10px;
}
.review-user {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}
.review-user strong {
  font-size: 13.5px;
  font-weight: 700;
}
.review-user span {
  font-size: 11.5px;
  color: var(--ink-4);
}
.review-text {
  margin-top: 10px;
  font-size: 13.5px;
  line-height: 1.8;
  color: var(--ink-2);
}
.review-reply {
  margin-top: 10px;
  padding: 9px 12px;
  border-radius: 10px;
  background: var(--paper-2);
  font-size: 12.5px;
  color: var(--ink-3);
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.review-reply strong {
  color: var(--cobalt);
  font-size: 12px;
}
@media (max-width: 980px) {
  .detail-grid {
    grid-template-columns: 1fr;
  }
  .buy-card {
    position: static;
  }
  .review-grid {
    grid-template-columns: 1fr;
  }
}
@media (max-width: 560px) {
  .spec-grid {
    grid-template-columns: 1fr;
  }
  .buy-actions {
    flex-direction: column;
  }
  .fav-btn {
    width: 100%;
  }
  .stage-meta {
    font-size: 11px;
    gap: 4px 12px;
  }
}
</style>
