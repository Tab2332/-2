<template>
  <div class="orders-page">
    <div class="container">
      <div class="page-hero orders-hero">
        <div>
          <h1>我的订单</h1>
          <p>查看订单进度，完成支付、续租、归还与评价。</p>
        </div>
        <router-link to="/computers" class="btn btn-ink">继续租电脑</router-link>
      </div>

      <div class="tabs" role="tablist" aria-label="订单状态筛选">
        <button
          v-for="t in tabs"
          :key="String(t.value)"
          type="button"
          role="tab"
          :aria-selected="active === t.value"
          :class="{ active: active === t.value }"
          @click="switchTab(t.value)"
        >{{ t.label }}</button>
      </div>

      <div v-if="loading" class="order-list">
        <div v-for="i in 3" :key="i" class="order-card sk"><el-skeleton :rows="4" animated /></div>
      </div>

      <EmptyBlock
        v-else-if="!orders.length"
        :title="active === null ? '还没有租赁订单' : '该状态下暂无订单'"
        :desc="active === null ? '挑一台心仪的电脑，按天租用，最快次日送达。' : '切换其他状态标签看看，或者去挑选新的电脑。'"
        :action-text="active === null ? '去挑电脑' : '查看全部订单'"
        @action="active === null ? router.push('/computers') : switchTab(null)"
      />

      <div v-else class="order-list">
        <article v-for="o in orders" :key="o.id" class="order-card">
          <div class="oc-head">
            <div class="oc-no">
              <span class="num">订单号 {{ o.orderNo }}</span>
              <em class="num">{{ fmtDateTimeFull(o.createTime) }} 下单</em>
            </div>
            <div class="oc-badges">
              <span v-if="o.overdueDays > 0 && (o.status === 2 || o.status === 3)" class="pill pill-danger">已逾期 {{ o.overdueDays }} 天</span>
              <OrderStatusPill :status="o.status" dot />
            </div>
          </div>

          <div v-if="o.status === 6 && o.rejectReason" class="oc-alert danger">
            审核未通过：{{ o.rejectReason }}（已支付款项已原路退回）
          </div>
          <div v-else-if="o.status === 5 && o.cancelReason" class="oc-alert">
            取消原因：{{ o.cancelReason }}
          </div>

          <div class="oc-body">
            <router-link :to="`/computers/${o.computerId}`" class="oc-thumb">
              <img :src="o.computerImage" :alt="o.computerName" />
            </router-link>
            <div class="oc-info">
              <router-link :to="`/computers/${o.computerId}`" class="oc-name">{{ o.computerName }}</router-link>
              <div class="oc-period">
                <span class="num">{{ o.startDate }} → {{ o.endDate }}</span>
                <i>共 {{ o.days }} 天</i>
                <i v-if="o.renewCount > 0" class="renew">已续租 {{ o.renewCount }} 次</i>
              </div>
              <div class="oc-meta">
                日租金 ¥{{ money(o.dailyRent) }} · 押金 ¥{{ money(o.deposit) }} · 收货人 {{ o.receiverName }}
              </div>
            </div>
            <div class="oc-money">
              <div class="oc-total"><span>首付合计</span><b class="num">¥{{ money2(o.totalAmount) }}</b></div>
              <div v-if="Number(o.renewAmount) > 0" class="oc-sub">含续租追加 ¥{{ money2(o.renewAmount) }}</div>
              <div v-if="o.pendingPaymentNo && o.pendingPaymentBizType === 1" class="oc-sub warn">待支付 ¥{{ money2(o.pendingPaymentAmount) }}</div>
              <div v-if="o.pendingPaymentNo && o.pendingPaymentBizType === 2" class="oc-sub warn">待支付续租 ¥{{ money2(o.pendingPaymentAmount) }}（{{ o.pendingPaymentDays }} 天）</div>
            </div>
          </div>

          <div class="oc-actions">
            <template v-if="o.status === 0">
              <button type="button" class="btn btn-ghost btn-sm" @click="onCancel(o)">取消订单</button>
              <button type="button" class="btn btn-primary btn-sm" :disabled="!o.pendingPaymentNo" @click="goPay(o)">去支付 ¥{{ money2(o.pendingPaymentAmount || o.totalAmount) }}</button>
            </template>
            <template v-else-if="o.status === 1">
              <button type="button" class="btn btn-ghost btn-sm" @click="onCancel(o)">取消订单</button>
              <button type="button" class="btn btn-ghost btn-sm" @click="openDetail(o)">查看详情</button>
            </template>
            <template v-else-if="o.status === 2">
              <button type="button" class="btn btn-ghost btn-sm" @click="onReturn(o)">申请归还</button>
              <button type="button" class="btn btn-ghost btn-sm" @click="openRenew(o)">申请续租</button>
              <button v-if="o.pendingPaymentNo && o.pendingPaymentBizType === 2" type="button" class="btn btn-ghost btn-sm pay-renew" @click="goPay(o)">继续支付续租</button>
              <button type="button" class="btn btn-ink btn-sm" @click="openDetail(o)">查看详情</button>
            </template>
            <template v-else-if="o.status === 3">
              <button type="button" class="btn btn-ghost btn-sm" @click="openDetail(o)">查看验收进度</button>
            </template>
            <template v-else-if="o.status === 4">
              <button type="button" class="btn btn-ghost btn-sm" @click="openDetail(o)">查看详情</button>
              <router-link :to="`/computers/${o.computerId}`" class="btn btn-ghost btn-sm">再次租赁</router-link>
              <button v-if="!o.reviewed" type="button" class="btn btn-primary btn-sm" @click="openReview(o)">去评价</button>
              <button v-else type="button" class="btn btn-ghost btn-sm" disabled>已评价</button>
            </template>
            <template v-else>
              <button type="button" class="btn btn-ghost btn-sm" @click="openDetail(o)">查看详情</button>
              <router-link :to="`/computers/${o.computerId}`" class="btn btn-ink btn-sm">再次租赁</router-link>
            </template>
          </div>
        </article>
      </div>

      <div v-if="total > size" class="pager">
        <el-pagination background layout="prev, pager, next" :total="total" :page-size="size" :current-page="page" @current-change="onPage" />
      </div>
    </div>

    <OrderDetailDrawer v-model="detailVisible" :order-id="detailId" @update:model-value="onDrawerToggle" />

    <!-- 续租 -->
    <el-dialog v-model="renewVisible" title="申请续租" width="min(480px, 92vw)">
      <div v-if="renewOrder" class="renew-dialog">
        <div class="rd-prod">
          <img :src="renewOrder.computerImage" :alt="renewOrder.computerName" />
          <div>
            <strong>{{ renewOrder.computerName }}</strong>
            <span>当前应还日期 <b class="num">{{ renewOrder.endDate }}</b> · 日租金 ¥{{ money(renewOrder.dailyRent) }}</span>
          </div>
        </div>
        <div class="rd-field">
          <label>续租天数</label>
          <div class="rd-days">
            <el-input-number v-model="renewDays" :min="1" :max="180" controls-position="right" style="width: 130px" />
            <button v-for="d in [3, 7, 15, 30]" :key="d" type="button" :class="{ active: renewDays === d }" @click="renewDays = d">{{ d }} 天</button>
          </div>
        </div>
        <div class="rd-summary">
          <div><span>续租后应还日期</span><b class="num">{{ addDays(renewOrder.endDate, renewDays) }}</b></div>
          <div><span>续租费用（¥{{ money(renewOrder.dailyRent) }} × {{ renewDays }} 天）</span><b class="num">¥{{ money2(renewAmount) }}</b></div>
        </div>
        <p class="rd-tip">确认后将生成续租支付单，完成支付后应还日期自动顺延；不重复收取押金。</p>
      </div>
      <template #footer>
        <el-button @click="renewVisible = false">再想想</el-button>
        <el-button type="primary" :loading="renewLoading" @click="confirmRenew">生成续租支付单</el-button>
      </template>
    </el-dialog>

    <!-- 评价 -->
    <el-dialog v-model="reviewVisible" title="评价本次租赁" width="min(500px, 92vw)">
      <div v-if="reviewOrder" class="review-dialog">
        <div class="rd-prod">
          <img :src="reviewOrder.computerImage" :alt="reviewOrder.computerName" />
          <div>
            <strong>{{ reviewOrder.computerName }}</strong>
            <span>订单 {{ reviewOrder.orderNo }}</span>
          </div>
        </div>
        <div class="rv-rate">
          <label>综合评分</label>
          <el-rate v-model="reviewForm.rating" size="large" show-text :texts="['很差', '较差', '一般', '满意', '非常满意']" />
        </div>
        <div class="rv-field">
          <label>评价内容</label>
          <el-input v-model="reviewForm.content" type="textarea" :rows="4" maxlength="800" show-word-limit placeholder="说说这台电脑的性能、成色、续航，以及租赁流程的体验吧" />
        </div>
      </div>
      <template #footer>
        <el-button @click="reviewVisible = false">取消</el-button>
        <el-button type="primary" :loading="reviewLoading" @click="submitReview">发布评价</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, watch, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { orderApi } from '@/api'
import { money, money2, fmtDateTimeFull, addDays } from '@/utils/format'
import OrderStatusPill from '@/components/OrderStatusPill.vue'
import OrderDetailDrawer from '@/components/OrderDetailDrawer.vue'
import EmptyBlock from '@/components/EmptyBlock.vue'

const route = useRoute()
const router = useRouter()

const tabs = [
  { label: '全部', value: null },
  { label: '待支付', value: 0 },
  { label: '待审核', value: 1 },
  { label: '租赁中', value: 2 },
  { label: '待归还', value: 3 },
  { label: '已完成', value: 4 },
  { label: '已取消', value: 5 },
  { label: '已拒绝', value: 6 }
]

const active = ref(null)
const orders = ref([])
const total = ref(0)
const page = ref(1)
const size = 6
const loading = ref(true)

const detailVisible = ref(false)
const detailId = ref(null)

const renewVisible = ref(false)
const renewOrder = ref(null)
const renewDays = ref(3)
const renewLoading = ref(false)
const renewAmount = computed(() => Number(renewOrder.value?.dailyRent || 0) * Number(renewDays.value || 0))

const reviewVisible = ref(false)
const reviewOrder = ref(null)
const reviewLoading = ref(false)
const reviewForm = reactive({ rating: 5, content: '' })

async function load() {
  loading.value = true
  try {
    const data = await orderApi.list({
      page: page.value,
      size,
      status: active.value === null ? undefined : active.value
    })
    orders.value = data.records || []
    total.value = Number(data.total || 0)
  } catch (e) {
    orders.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function switchTab(value) {
  active.value = value
  page.value = 1
  load()
}

function onPage(p) {
  page.value = p
  load()
  window.scrollTo({ top: 140, behavior: 'smooth' })
}

function goPay(o) {
  router.push({ path: `/pay/${o.id}`, query: { paymentNo: o.pendingPaymentNo || undefined } })
}

async function onCancel(o) {
  const isPaid = o.status === 1
  try {
    await ElMessageBox.confirm(
      isPaid
        ? '该订单已支付，取消后将全额退还租金与押金，库存同时释放。确认取消吗？'
        : '取消后订单占用的库存会被释放，确认取消该订单吗？',
      '取消订单',
      { confirmButtonText: '确认取消', cancelButtonText: '再想想', type: 'warning' }
    )
  } catch (e) {
    return
  }
  await orderApi.cancel(o.id)
  ElMessage.success(isPaid ? '订单已取消，款项将原路退回' : '订单已取消')
  load()
}

async function onReturn(o) {
  const overdue = o.overdueDays > 0 ? `当前已逾期 ${o.overdueDays} 天，验收时将按日租金的 1.5 倍/天从押金中扣除逾期费用。` : ''
  try {
    await ElMessageBox.confirm(
      `提交归还申请后，请将电脑及配件寄回或送至门店，工作人员会在 1 个工作日内完成验机与押金结算。${overdue}`,
      '申请归还',
      { confirmButtonText: '提交归还申请', cancelButtonText: '再想想', type: overdue ? 'warning' : 'info' }
    )
  } catch (e) {
    return
  }
  await orderApi.applyReturn(o.id)
  ElMessage.success('归还申请已提交，请等待工作人员验收')
  load()
}

function openRenew(o) {
  renewOrder.value = o
  renewDays.value = 3
  renewVisible.value = true
}

async function confirmRenew() {
  if (!renewOrder.value) return
  renewLoading.value = true
  try {
    const res = await orderApi.renew(renewOrder.value.id, Number(renewDays.value))
    renewVisible.value = false
    ElMessage.success('续租支付单已生成，请完成支付')
    router.push({ path: `/pay/${renewOrder.value.id}`, query: { paymentNo: res.paymentNo } })
  } finally {
    renewLoading.value = false
  }
}

function openReview(o) {
  reviewOrder.value = o
  reviewForm.rating = 5
  reviewForm.content = ''
  reviewVisible.value = true
}

async function submitReview() {
  if (!reviewOrder.value) return
  if (!reviewForm.content.trim()) {
    ElMessage.warning('请填写评价内容')
    return
  }
  reviewLoading.value = true
  try {
    await orderApi.review(reviewOrder.value.id, { rating: reviewForm.rating, content: reviewForm.content.trim() })
    reviewVisible.value = false
    ElMessage.success('评价发布成功，感谢你的反馈')
    load()
  } finally {
    reviewLoading.value = false
  }
}

function openDetail(o) {
  detailId.value = o.id
  detailVisible.value = true
}

function onDrawerToggle(val) {
  if (!val) load()
}

onMounted(() => {
  if (route.query.detail) {
    detailId.value = Number(route.query.detail)
    detailVisible.value = true
  }
  load()
})

watch(
  () => route.query.detail,
  (val) => {
    if (val && Number(val) !== detailId.value) {
      detailId.value = Number(val)
      detailVisible.value = true
    }
  }
)
</script>

<style scoped>
.orders-page {
  padding-bottom: 24px;
}
.orders-hero {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
}
.tabs {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 18px;
}
.tabs button {
  height: 36px;
  padding: 0 15px;
  border-radius: 999px;
  border: 1px solid var(--line);
  background: #fff;
  font-size: 13.5px;
  font-weight: 600;
  color: var(--ink-2);
  cursor: pointer;
  transition: all 0.15s ease;
}
.tabs button:hover {
  border-color: var(--ink);
}
.tabs button.active {
  background: var(--ink);
  border-color: var(--ink);
  color: #fff;
}
.order-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.order-card {
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 18px;
  padding: 16px 20px 16px;
  transition: border-color 0.15s ease;
}
.order-card:hover {
  border-color: #c2cad5;
}
.order-card.sk {
  padding: 22px;
}
.oc-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  padding-bottom: 11px;
  border-bottom: 1px dashed var(--line-soft);
}
.oc-no {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px 12px;
  font-size: 13px;
  font-weight: 600;
  color: var(--ink-2);
}
.oc-no em {
  font-style: normal;
  font-size: 12px;
  font-weight: 500;
  color: var(--ink-4);
}
.oc-badges {
  display: flex;
  align-items: center;
  gap: 6px;
}
.oc-alert {
  margin-top: 10px;
  padding: 8px 12px;
  border-radius: 9px;
  background: var(--amber-soft);
  color: #8a4b00;
  font-size: 12.5px;
}
.oc-alert.danger {
  background: var(--red-soft);
  color: #a52a2e;
}
.oc-body {
  display: flex;
  gap: 16px;
  padding: 14px 0 12px;
  align-items: flex-start;
}
.oc-thumb {
  width: 148px;
  height: 108px;
  border-radius: 12px;
  overflow: hidden;
  background: var(--paper-2);
  flex-shrink: 0;
}
.oc-thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.3s ease;
}
.oc-thumb:hover img {
  transform: scale(1.04);
}
.oc-info {
  flex: 1;
  min-width: 0;
}
.oc-name {
  font-size: 16px;
  font-weight: 800;
  line-height: 1.4;
  color: var(--ink);
  display: inline-block;
}
.oc-name:hover {
  color: var(--cobalt);
}
.oc-period {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px 8px;
  margin-top: 8px;
  font-size: 13px;
  font-weight: 600;
  color: var(--ink-2);
}
.oc-period i {
  font-style: normal;
  font-size: 11.5px;
  font-weight: 600;
  padding: 2px 7px;
  border-radius: 6px;
  background: var(--cobalt-soft);
  color: var(--cobalt);
}
.oc-period i.renew {
  background: var(--violet-soft);
  color: var(--violet);
}
.oc-meta {
  margin-top: 6px;
  font-size: 12.5px;
  color: var(--ink-4);
}
.oc-money {
  flex-shrink: 0;
  text-align: right;
  padding-left: 10px;
}
.oc-total {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 1px;
}
.oc-total span {
  font-size: 11.5px;
  color: var(--ink-4);
}
.oc-total b {
  font-size: 20px;
  font-weight: 700;
  color: var(--ink);
}
.oc-sub {
  margin-top: 2px;
  font-size: 11.5px;
  color: var(--ink-3);
}
.oc-sub.warn {
  color: var(--amber);
  font-weight: 600;
}
.oc-actions {
  display: flex;
  justify-content: flex-end;
  flex-wrap: wrap;
  gap: 8px;
  padding-top: 12px;
  border-top: 1px dashed var(--line-soft);
}
.oc-actions .btn {
  height: 34px;
  padding: 0 14px;
  font-size: 12.5px;
}
.pay-renew {
  border-color: var(--amber);
  color: var(--amber);
}
.pager {
  display: flex;
  justify-content: center;
  margin-top: 22px;
}
/* 续租 / 评价弹窗 */
.rd-prod {
  display: flex;
  gap: 12px;
  align-items: center;
  padding: 10px 12px;
  border-radius: 12px;
  background: var(--paper-2);
}
.rd-prod img {
  width: 72px;
  height: 54px;
  object-fit: cover;
  border-radius: 9px;
  background: #fff;
  flex-shrink: 0;
}
.rd-prod div {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}
.rd-prod strong {
  font-size: 14px;
  font-weight: 700;
  line-height: 1.4;
}
.rd-prod span {
  font-size: 12.5px;
  color: var(--ink-3);
}
.rd-field {
  margin-top: 16px;
}
.rd-field label,
.rv-field label,
.rv-rate label {
  display: block;
  margin-bottom: 7px;
  font-size: 13px;
  font-weight: 700;
  color: var(--ink-2);
}
.rd-days {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 7px;
}
.rd-days button {
  height: 32px;
  padding: 0 11px;
  border-radius: 8px;
  border: 1px solid var(--line);
  background: #fff;
  font-size: 12.5px;
  font-weight: 600;
  color: var(--ink-2);
  cursor: pointer;
}
.rd-days button.active {
  background: var(--ink);
  border-color: var(--ink);
  color: #fff;
}
.rd-summary {
  margin-top: 16px;
  padding: 11px 13px;
  border-radius: 12px;
  background: var(--cobalt-soft);
}
.rd-summary div {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 4px 0;
  font-size: 13px;
  color: #33448f;
}
.rd-summary b {
  color: var(--cobalt);
  font-weight: 700;
}
.rd-tip {
  margin-top: 10px;
  font-size: 12px;
  line-height: 1.65;
  color: var(--ink-4);
}
.rv-rate {
  margin-top: 16px;
  display: flex;
  align-items: center;
  gap: 14px;
}
.rv-rate label {
  margin-bottom: 0;
}
.rv-field {
  margin-top: 14px;
}
@media (max-width: 760px) {
  .oc-body {
    flex-wrap: wrap;
  }
  .oc-thumb {
    width: 110px;
    height: 82px;
  }
  .oc-money {
    width: 100%;
    text-align: left;
    padding-left: 0;
    display: flex;
    align-items: baseline;
    gap: 10px;
    flex-wrap: wrap;
  }
  .oc-total {
    flex-direction: row;
    align-items: baseline;
    gap: 6px;
  }
  .oc-actions {
    justify-content: flex-start;
  }
}
</style>
