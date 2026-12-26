<template>
  <div class="pay-page">
    <div class="container">
      <div v-if="loading" class="panel pay-loading"><el-skeleton :rows="6" animated /></div>

      <EmptyBlock
        v-else-if="!detail"
        title="没有找到这笔订单"
        desc="订单可能不存在，或者不属于当前账号。"
        action-text="返回我的订单"
        @action="router.push('/orders')"
      />

      <!-- 支付成功 -->
      <div v-else-if="paidResult" class="pay-result panel">
        <div class="result-check" aria-hidden="true">
          <svg viewBox="0 0 72 72" width="86" height="86">
            <circle cx="36" cy="36" r="34" fill="#e3f6ee" />
            <circle cx="36" cy="36" r="26" fill="#0e9f6e" />
            <path d="M24 37l8 8 16-18" fill="none" stroke="#fff" stroke-width="4.5" stroke-linecap="round" stroke-linejoin="round" />
          </svg>
        </div>
        <h2>支付成功</h2>
        <div class="result-amount num">¥{{ money2(paidResult.amount) }}</div>
        <p v-if="paidResult.bizType === 2">续租天数已顺延至应还日期，订单当前状态：{{ paidResult.orderStatusText }}。</p>
        <p v-else>订单已进入「{{ paidResult.orderStatusText }}」，平台审核通过后将进入租赁期并安排发货。</p>
        <div class="result-meta">
          <span>支付单号 <b class="num">{{ paidResult.paymentNo }}</b></span>
          <span>支付时间 <b class="num">{{ fmtDateTimeFull(paidResult.paidTime) }}</b></span>
        </div>
        <div class="result-actions">
          <button type="button" class="btn btn-primary btn-lg" @click="router.push({ path: '/orders', query: { detail: detail.id } })">查看订单详情</button>
          <router-link to="/computers" class="btn btn-ghost btn-lg">继续逛逛</router-link>
        </div>
      </div>

      <!-- 无需支付 / 支付单不可用 -->
      <div v-else-if="!target" class="pay-result panel">
        <div class="result-icon" :class="stateInfo.tone">{{ stateInfo.icon }}</div>
        <h2>{{ stateInfo.title }}</h2>
        <p>{{ stateInfo.desc }}</p>
        <div class="result-meta">
          <span>订单编号 <b class="num">{{ detail.orderNo }}</b></span>
          <span>订单状态 <b>{{ detail.statusText }}</b></span>
        </div>
        <div class="result-actions">
          <button type="button" class="btn btn-primary btn-lg" @click="router.push({ path: '/orders', query: { detail: detail.id } })">查看订单详情</button>
          <router-link to="/computers" class="btn btn-ghost btn-lg">继续逛逛</router-link>
        </div>
      </div>

      <!-- 超时 -->
      <div v-else-if="expired" class="pay-result panel">
        <div class="result-icon warn">⏱</div>
        <h2>支付已超时</h2>
        <p>该支付单已超过 30 分钟支付时限，订单将自动取消并释放库存，请重新下单。</p>
        <div class="result-actions">
          <button type="button" class="btn btn-primary btn-lg" @click="router.push('/orders')">查看我的订单</button>
          <router-link to="/computers" class="btn btn-ghost btn-lg">重新选机</router-link>
        </div>
      </div>

      <!-- 收银台 -->
      <template v-else>
        <div class="page-hero pay-hero">
          <div>
            <h1>收银台</h1>
            <p>订单 {{ detail.orderNo }} · {{ target.bizType === 2 ? '续租支付' : '订单支付' }}</p>
          </div>
          <span class="secure-tag"><el-icon :size="14"><Lock /></el-icon>模拟支付环境 · 不会产生真实扣款</span>
        </div>

        <div class="pay-grid">
          <section class="panel pay-main">
            <div class="pay-amount-label">{{ target.bizType === 2 ? '续租应付金额' : '订单应付金额' }}</div>
            <div class="pay-amount num"><small>¥</small>{{ money2(target.amount) }}</div>
            <div v-if="target.bizType === 1" class="pay-timer" :class="{ urgent: remainingSeconds <= 300 }">
              <el-icon :size="15"><Timer /></el-icon>
              支付剩余 <b class="num">{{ countdownText }}</b>
              <span>· 超时后支付单自动关闭</span>
            </div>
            <div v-else class="pay-timer">
              <el-icon :size="15"><Timer /></el-icon>
              续租支付单长期有效
              <span>· 重新申请续租或申请归还后，本支付单自动失效</span>
            </div>

            <div class="method-title">选择支付方式</div>
            <div class="methods" role="radiogroup" aria-label="支付方式">
              <button type="button" class="method" :class="{ active: payType === 'ALIPAY' }" role="radio" :aria-checked="payType === 'ALIPAY'" @click="payType = 'ALIPAY'">
                <span class="m-logo alipay">支</span>
                <span class="m-text"><strong>支付宝</strong><small>推荐 · 模拟即时到账</small></span>
                <span class="m-radio"></span>
              </button>
              <button type="button" class="method" :class="{ active: payType === 'WECHAT' }" role="radio" :aria-checked="payType === 'WECHAT'" @click="payType = 'WECHAT'">
                <span class="m-logo wechat">微</span>
                <span class="m-text"><strong>微信支付</strong><small>模拟即时到账</small></span>
                <span class="m-radio"></span>
              </button>
            </div>

            <button type="button" class="btn btn-primary btn-lg pay-btn" :disabled="submitting" @click="doPay">
              <span v-if="submitting" class="spinner"></span>
              {{ submitting ? '支付处理中…' : `确认支付 ¥${money2(target.amount)}` }}
            </button>
            <p class="pay-note">点击「确认支付」即完成模拟支付。真实业务中此处会跳转支付宝 / 微信支付网关，并在支付成功后接收异步回调。</p>
          </section>

          <aside class="panel pay-side">
            <h3>{{ target.bizType === 2 ? '续租信息' : '订单信息' }}</h3>
            <div class="side-prod">
              <img :src="detail.computerImage" :alt="detail.computerName" />
              <div>
                <strong>{{ detail.computerName }}</strong>
                <span>{{ detail.startDate }} → {{ detail.endDate }} · {{ detail.days }} 天</span>
              </div>
            </div>
            <div class="side-rows">
              <template v-if="target.bizType === 2">
                <div class="side-row"><span>续租天数</span><b class="num">{{ target.extendDays }} 天</b></div>
                <div class="side-row"><span>续租租金（¥{{ money(detail.dailyRent) }} × {{ target.extendDays }} 天）</span><b class="num">¥{{ money2(target.amount) }}</b></div>
              </template>
              <template v-else>
                <div class="side-row"><span>租金（¥{{ money(detail.dailyRent) }} × {{ detail.days }} 天）</span><b class="num">¥{{ money2(detail.rentAmount) }}</b></div>
                <div class="side-row"><span>押金（归还后退还）</span><b class="num">¥{{ money2(detail.depositAmount) }}</b></div>
              </template>
              <div class="side-row total"><span>应付金额</span><b class="num">¥{{ money2(target.amount) }}</b></div>
            </div>
            <div class="side-info">
              <div><label>收货人</label><span>{{ detail.receiverName }} {{ detail.receiverPhone }}</span></div>
              <div><label>收货地址</label><span>{{ detail.receiverAddress }}</span></div>
              <div v-if="detail.remark"><label>备注</label><span>{{ detail.remark }}</span></div>
            </div>
            <router-link :to="{ path: '/orders', query: { detail: detail.id } }" class="side-link">查看订单详情</router-link>
          </aside>
        </div>
      </template>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { orderApi, paymentApi } from '@/api'
import { money, money2, fmtDateTimeFull } from '@/utils/format'
import EmptyBlock from '@/components/EmptyBlock.vue'

const route = useRoute()
const router = useRouter()

const loading = ref(true)
const detail = ref(null)
const target = ref(null)
const payType = ref('ALIPAY')
const submitting = ref(false)
const paidResult = ref(null)
const expired = ref(false)
const remainingSeconds = ref(0)
let timer = null

const countdownText = computed(() => {
  const s = Math.max(0, remainingSeconds.value)
  const m = Math.floor(s / 60)
  const sec = s % 60
  return `${String(m).padStart(2, '0')}:${String(sec).padStart(2, '0')}`
})

const stateInfo = computed(() => {
  const st = detail.value ? detail.value.status : 0
  if (st === 0) return { icon: '⏳', tone: 'warn', title: '暂无可支付的支付单', desc: '可能已超时关闭，请返回订单列表查看最新状态。' }
  if (st === 1) return { icon: '✓', tone: 'ok', title: '订单已支付，等待平台审核', desc: '平台审核通过后订单会进入租赁期，无需重复支付。' }
  if (st === 2) return { icon: '✓', tone: 'ok', title: '订单正在租赁中', desc: '当前没有待支付的续租单，如需延长租期请在订单页申请续租。' }
  if (st === 3) return { icon: '✓', tone: 'ok', title: '归还申请已提交', desc: '等待工作人员验收结算，押金会在验收后按规则退回。' }
  if (st === 4) return { icon: '✓', tone: 'ok', title: '订单已完成', desc: '感谢使用极客租，期待你的评价与再次光临。' }
  if (st === 5) return { icon: '×', tone: 'muted', title: '订单已取消', desc: '该订单已取消，如仍需租赁请重新下单。' }
  return { icon: '×', tone: 'danger', title: '订单未通过审核', desc: detail.value.rejectReason || '支付的款项已原路退回。' }
})

function pickTarget(d) {
  const list = d.payments || []
  const pending = list.filter((p) => p.status === 0)
  const qNo = route.query.paymentNo
  if (qNo) {
    const exact = pending.find((p) => p.paymentNo === qNo)
    if (exact) return exact
  }
  if (d.status === 0) {
    return pending.find((p) => p.bizType === 1) || null
  }
  if (d.status === 2) {
    return pending.find((p) => p.bizType === 2) || null
  }
  return pending[0] || null
}

function startCountdown(payment) {
  if (timer) {
    clearInterval(timer)
    timer = null
  }
  expired.value = false
  remainingSeconds.value = 0
  // 只有订单首付（bizType=1）有 30 分钟支付时限，用支付单创建时间 + 30 分钟计算剩余秒数；
  // 续租支付单（bizType=2）后端不设超时，由重新申请续租或申请归还时关闭，所以前端不给它显示倒计时
  if (!payment || !payment.createTime || payment.bizType !== 1) return
  const created = new Date(String(payment.createTime).replace(/-/g, '/')).getTime()
  const expireAt = created + 30 * 60 * 1000
  const tick = () => {
    const diff = Math.floor((expireAt - Date.now()) / 1000)
    remainingSeconds.value = Math.max(0, diff)
    if (diff <= 0) {
      expired.value = true
      clearInterval(timer)
      timer = null
    }
  }
  tick()
  if (!expired.value) {
    timer = setInterval(tick, 1000)
  }
}

async function load() {
  loading.value = true
  try {
    const d = await orderApi.detail(route.params.orderId)
    detail.value = d
    target.value = pickTarget(d)
    startCountdown(target.value)
  } catch (e) {
    detail.value = null
  } finally {
    loading.value = false
  }
}

async function doPay() {
  if (submitting.value || !target.value || expired.value) return
  submitting.value = true
  try {
    const res = await paymentApi.pay(target.value.paymentNo, payType.value)
    paidResult.value = res
    if (timer) {
      clearInterval(timer)
      timer = null
    }
    window.scrollTo({ top: 0, behavior: 'smooth' })
  } catch (e) {
    // 支付失败（如订单超时/状态变化），重新加载订单状态与待支付目标
    try {
      const d = await orderApi.detail(route.params.orderId)
      detail.value = d
      target.value = pickTarget(d)
      startCountdown(target.value)
    } catch (err) {
      // ignore
    }
  } finally {
    submitting.value = false
  }
}

onMounted(load)
onUnmounted(() => {
  if (timer) clearInterval(timer)
})
</script>

<style scoped>
.pay-page {
  padding-bottom: 24px;
}
.pay-loading {
  margin-top: 34px;
  padding: 28px;
}
.pay-hero {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
}
.secure-tag {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 6px 11px;
  border-radius: 999px;
  background: #fff;
  border: 1px solid var(--line);
  font-size: 12px;
  font-weight: 600;
  color: var(--ink-3);
  margin-bottom: 6px;
}
.pay-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.12fr) minmax(0, 0.88fr);
  gap: 22px;
  align-items: start;
}
.pay-main {
  padding: 26px 28px 22px;
}
.pay-amount-label {
  font-size: 13px;
  color: var(--ink-3);
  font-weight: 600;
}
.pay-amount {
  margin-top: 4px;
  font-size: 52px;
  font-weight: 700;
  line-height: 1.1;
  letter-spacing: -0.02em;
}
.pay-amount small {
  font-size: 24px;
  margin-right: 4px;
  font-weight: 600;
}
.pay-timer {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  margin-top: 12px;
  padding: 6px 11px;
  border-radius: 9px;
  background: var(--amber-soft);
  color: var(--amber);
  font-size: 12.5px;
  font-weight: 600;
}
.pay-timer b {
  font-size: 14px;
  font-weight: 700;
}
.pay-timer span {
  font-weight: 500;
  opacity: 0.8;
}
.pay-timer.urgent {
  background: var(--red-soft);
  color: var(--red);
}
.method-title {
  margin-top: 24px;
  margin-bottom: 10px;
  font-size: 13px;
  font-weight: 700;
  color: var(--ink-2);
}
.methods {
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.method {
  display: flex;
  align-items: center;
  gap: 12px;
  width: 100%;
  padding: 12px 14px;
  border-radius: 14px;
  border: 1.5px solid var(--line);
  background: #fff;
  cursor: pointer;
  text-align: left;
  transition: border-color 0.15s ease, background 0.15s ease;
}
.method:hover {
  border-color: #b7c0cc;
}
.method.active {
  border-color: var(--cobalt);
  background: #f6f8ff;
  box-shadow: 0 0 0 3px rgba(31, 73, 242, 0.1);
}
.m-logo {
  width: 40px;
  height: 40px;
  border-radius: 11px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-weight: 800;
  font-size: 18px;
  flex-shrink: 0;
}
.m-logo.alipay { background: #1677ff; }
.m-logo.wechat { background: #07c160; }
.m-text {
  flex: 1;
  display: flex;
  flex-direction: column;
}
.m-text strong {
  font-size: 14.5px;
  font-weight: 700;
}
.m-text small {
  font-size: 12px;
  color: var(--ink-4);
  margin-top: 1px;
}
.m-radio {
  width: 18px;
  height: 18px;
  border-radius: 50%;
  border: 1.5px solid #c5ccd6;
  position: relative;
  flex-shrink: 0;
}
.method.active .m-radio {
  border-color: var(--cobalt);
}
.method.active .m-radio::after {
  content: '';
  position: absolute;
  inset: 3px;
  border-radius: 50%;
  background: var(--cobalt);
}
.pay-btn {
  width: 100%;
  margin-top: 20px;
  height: 50px;
  font-size: 15.5px;
}
.spinner {
  width: 15px;
  height: 15px;
  border: 2px solid rgba(255, 255, 255, 0.4);
  border-top-color: #fff;
  border-radius: 50%;
  animation: spin 0.7s linear infinite;
}
@keyframes spin {
  to { transform: rotate(360deg); }
}
.pay-note {
  margin-top: 12px;
  font-size: 11.5px;
  line-height: 1.7;
  color: var(--ink-4);
}
.pay-side {
  padding: 22px 20px 18px;
}
.pay-side h3 {
  font-size: 15.5px;
  font-weight: 800;
}
.side-prod {
  display: flex;
  gap: 10px;
  align-items: center;
  margin-top: 12px;
  padding-bottom: 12px;
  border-bottom: 1px dashed var(--line);
}
.side-prod img {
  width: 68px;
  height: 52px;
  object-fit: cover;
  border-radius: 9px;
  background: var(--paper-2);
  flex-shrink: 0;
}
.side-prod div {
  display: flex;
  flex-direction: column;
  min-width: 0;
}
.side-prod strong {
  font-size: 13.5px;
  font-weight: 700;
  line-height: 1.4;
}
.side-prod span {
  font-size: 12px;
  color: var(--ink-4);
  margin-top: 2px;
}
.side-rows {
  padding: 8px 0 4px;
}
.side-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 10px;
  padding: 5px 0;
  font-size: 12.5px;
  color: var(--ink-3);
}
.side-row b {
  color: var(--ink-2);
  font-weight: 600;
}
.side-row.total {
  margin-top: 4px;
  padding-top: 9px;
  border-top: 1px solid var(--line-soft);
  font-size: 13.5px;
  font-weight: 700;
  color: var(--ink);
}
.side-row.total b {
  font-size: 18px;
  font-weight: 700;
  color: var(--ink);
}
.side-info {
  margin-top: 8px;
  padding: 10px 12px;
  border-radius: 11px;
  background: var(--paper-2);
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.side-info div {
  display: flex;
  gap: 8px;
  font-size: 12px;
  line-height: 1.55;
}
.side-info label {
  flex-shrink: 0;
  color: var(--ink-4);
  width: 52px;
}
.side-info span {
  color: var(--ink-2);
}
.side-link {
  display: inline-block;
  margin-top: 12px;
  font-size: 12.5px;
  font-weight: 600;
  color: var(--cobalt);
}
.side-link:hover {
  text-decoration: underline;
}

/* 结果态 */
.pay-result {
  max-width: 640px;
  margin: 48px auto 0;
  padding: 40px 32px 34px;
  text-align: center;
}
.result-check {
  display: flex;
  justify-content: center;
  animation: pop-in 0.45s ease both;
}
.result-icon {
  width: 76px;
  height: 76px;
  margin: 0 auto;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 32px;
  font-weight: 800;
  background: var(--paper);
  color: var(--ink-2);
}
.result-icon.ok { background: var(--green-soft); color: var(--green); }
.result-icon.warn { background: var(--amber-soft); color: var(--amber); }
.result-icon.danger { background: var(--red-soft); color: var(--red); }
.result-icon.muted { background: #e9edf1; color: var(--ink-3); }
.pay-result h2 {
  margin-top: 16px;
  font-family: var(--font-display);
  font-size: 26px;
  font-weight: 900;
}
.result-amount {
  margin-top: 8px;
  font-size: 42px;
  font-weight: 700;
  letter-spacing: -0.02em;
}
.pay-result p {
  margin-top: 8px;
  font-size: 14px;
  color: var(--ink-3);
  line-height: 1.75;
}
.result-meta {
  margin-top: 18px;
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 8px 24px;
  font-size: 12.5px;
  color: var(--ink-3);
}
.result-meta b {
  color: var(--ink-2);
  font-weight: 600;
  margin-left: 4px;
}
.result-actions {
  margin-top: 24px;
  display: flex;
  justify-content: center;
  gap: 12px;
  flex-wrap: wrap;
}
@media (max-width: 900px) {
  .pay-grid {
    grid-template-columns: 1fr;
  }
  .pay-result {
    margin-top: 24px;
    padding: 30px 20px 26px;
  }
  .pay-main {
    padding: 20px 18px;
  }
  .pay-amount {
    font-size: 42px;
  }
}
</style>
